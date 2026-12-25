package br.ariel.contratacao;

import br.ariel.acesso.dominio.Cliente;
import br.ariel.contratacao.dominio.ChaveCte;
import br.ariel.contratacao.dominio.Uf;
import br.ariel.tarifacao.dominio.Transportadora;
import java.io.InputStream;
import java.io.StringReader;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import javax.xml.XMLConstants;
import javax.xml.crypto.MarshalException;
import javax.xml.crypto.dsig.CanonicalizationMethod;
import javax.xml.crypto.dsig.DigestMethod;
import javax.xml.crypto.dsig.SignatureMethod;
import javax.xml.crypto.dsig.Transform;
import javax.xml.crypto.dsig.XMLSignatureException;
import javax.xml.crypto.dsig.XMLSignatureFactory;
import javax.xml.crypto.dsig.dom.DOMSignContext;
import javax.xml.crypto.dsig.spec.C14NMethodParameterSpec;
import javax.xml.crypto.dsig.spec.TransformParameterSpec;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder;
import org.bouncycastle.operator.OperatorCreationException;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.bootstrap.DOMImplementationRegistry;
import org.w3c.dom.ls.DOMImplementationLS;
import org.w3c.dom.ls.LSInput;
import org.xml.sax.SAXException;

/**
 * CT-e simulado: monta, assina e valida no XSD oficial, sem falar com a SEFAZ. Sai sempre em homologação, com um
 * certificado gerado na subida e sem valor fiscal.
 */
@Component
class EmissorCte {

    record Dados(Transportadora transportadora, Cliente tomador, Uf origem, Uf destino, long totalCentavos,
                 long pesoKg, long valorNotaCentavos, long numero, ZonedDateTime emissao) {
    }

    record Autorizado(ChaveCte chave, String protocolo, String xml) {
    }

    private static final String NS = "http://www.portalfiscal.inf.br/cte";
    private static final String SEM_VALOR = "CTE EMITIDO EM AMBIENTE DE HOMOLOGACAO - SEM VALOR FISCAL";
    private static final int SERIE = 1;

    private final SecureRandom sorteio = new SecureRandom();
    private final Schema esquema;
    private final KeyPair chaves;
    private final X509Certificate certificado;

    EmissorCte() throws SAXException, GeneralSecurityException, OperatorCreationException {
        var fabrica = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
        fabrica.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        fabrica.setResourceResolver(EmissorCte::resolver);
        esquema = fabrica.newSchema(new StreamSource(abrir("cte_v4.00.xsd")));
        var gerador = KeyPairGenerator.getInstance("RSA");
        gerador.initialize(2048);
        chaves = gerador.generateKeyPair();
        var nome = new X500Name("CN=ARIEL SIMULADOR SEM VALOR FISCAL");
        var inicio = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        certificado = new JcaX509CertificateConverter().getCertificate(new JcaX509v3CertificateBuilder(nome,
                BigInteger.ONE, Date.from(inicio), Date.from(inicio.plus(Duration.ofDays(365))), nome,
                chaves.getPublic()).build(new JcaContentSignerBuilder("SHA256withRSA").build(chaves.getPrivate())));
    }

    /** Resolve os {@code include} do esquema dentro da aplicação. Nada é buscado na rede. */
    private static LSInput resolver(String tipo, String namespace, String publicId, String systemId, String base) {
        try {
            var fabrica = (DOMImplementationLS) DOMImplementationRegistry.newInstance().getDOMImplementation("LS");
            var entrada = fabrica.createLSInput();
            entrada.setSystemId(systemId);
            entrada.setByteStream(abrir(systemId.substring(systemId.lastIndexOf('/') + 1)));
            return entrada;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("leitor de XML indisponível", e);
        }
    }

    private static InputStream abrir(String arquivo) {
        return Objects.requireNonNull(EmissorCte.class.getResourceAsStream("/xsd/cte-4.00/" + arquivo), arquivo);
    }

    Autorizado emitir(Dados d) {
        int codigo = sorteio.nextInt(100_000_000);
        var chave = ChaveCte.gerar(d.origem().codigo, YearMonth.from(d.emissao()), d.transportadora().cnpj(), SERIE,
                d.numero(), codigo);
        try {
            var documento = montar(d, chave, codigo);
            assinar(documento, chave);
            String xml = texto(documento);
            validar(xml);
            // O simulador autoriza tudo o que passa no esquema.
            return new Autorizado(chave, "SIMULADO%011d".formatted(d.numero()), xml);
        } catch (GeneralSecurityException | MarshalException | XMLSignatureException | TransformerException
                | ParserConfigurationException e) {
            throw new IllegalStateException("não foi possível emitir o CT-e simulado", e);
        }
    }

    void validar(String xml) {
        try {
            var validador = esquema.newValidator();
            validador.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            validador.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            validador.validate(new StreamSource(new StringReader(xml)));
        } catch (SAXException e) {
            throw new IllegalStateException("CT-e recusado pelo esquema: " + e.getMessage(), e);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private static Document montar(Dados d, ChaveCte chave, int codigo) throws ParserConfigurationException {
        var documento = DocumentBuilderFactory.newNSInstance().newDocumentBuilder().newDocument();
        var cte = documento.createElementNS(NS, "CTe");
        documento.appendChild(cte);
        var inf = filho(cte, "infCte");
        inf.setAttribute("versao", "4.00");
        inf.setAttribute("Id", "CTe" + chave.valor());
        inf.setIdAttribute("Id", true);

        var ide = filho(inf, "ide");
        campos(ide, "cUF", d.origem().codigo, "cCT", "%08d".formatted(codigo),
                "CFOP", d.origem() == d.destino() ? 5353 : 6353, "natOp", "PRESTACAO DE SERVICO DE TRANSPORTE",
                "mod", 57, "serie", SERIE, "nCT", d.numero(),
                "dhEmi", d.emissao().truncatedTo(ChronoUnit.SECONDS).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                "tpImp", 1, "tpEmis", 1, "cDV", chave.valor().charAt(43), "tpAmb", 2, "tpCTe", 0, "procEmi", 0,
                "verProc", "ariel",
                "cMunEnv", d.origem().codigoCapital, "xMunEnv", d.origem().capital, "UFEnv", d.origem(),
                "modal", "01", "tpServ", 0,
                "cMunIni", d.origem().codigoCapital, "xMunIni", d.origem().capital, "UFIni", d.origem(),
                "cMunFim", d.destino().codigoCapital, "xMunFim", d.destino().capital, "UFFim", d.destino(),
                "retira", 1, "indIEToma", 9);
        var tomador = filho(ide, "toma4");
        campos(tomador, "toma", 4, "CNPJ", d.tomador().cnpj(), "xNome", SEM_VALOR);
        endereco(filho(tomador, "enderToma"), d.origem());

        var emitente = filho(inf, "emit");
        campos(emitente, "CNPJ", d.transportadora().cnpj(), "xNome", SEM_VALOR);
        endereco(filho(emitente, "enderEmit"), d.origem());
        campos(emitente, "CRT", 3);

        campos(filho(inf, "vPrest"), "vTPrest", reais(d.totalCentavos()), "vRec", reais(d.totalCentavos()));
        // Isento: tributação real está fora do escopo do simulador.
        campos(filho(filho(filho(inf, "imp"), "ICMS"), "ICMS45"), "CST", 40);

        var normal = filho(inf, "infCTeNorm");
        var carga = filho(normal, "infCarga");
        campos(carga, "vCarga", reais(d.valorNotaCentavos()), "proPred", "CARGA GERAL");
        campos(filho(carga, "infQ"), "cUnid", "01", "tpMed", "PESO BRUTO", "qCarga", d.pesoKg() + ".0000");
        var modal = filho(normal, "infModal");
        modal.setAttribute("versaoModal", "4.00");
        campos(filho(modal, "rodo"), "RNTRC", "00000000");
        return documento;
    }

    private static void endereco(Element e, Uf uf) {
        campos(e, "xLgr", "RUA FICTICIA", "nro", "1", "xBairro", "CENTRO", "cMun", uf.codigoCapital, "xMun", uf.capital,
                "UF", uf);
    }

    private void assinar(Document documento, ChaveCte chave)
            throws GeneralSecurityException, MarshalException, XMLSignatureException {
        // O leiaute do CT-e exige RSA-SHA1; o JDK recusa SHA-1 só na validação segura, não na assinatura.
        var fabrica = XMLSignatureFactory.getInstance("DOM");
        var semParametros = (C14NMethodParameterSpec) null;
        var referencia = fabrica.newReference("#CTe" + chave.valor(), fabrica.newDigestMethod(DigestMethod.SHA1, null),
                List.of(fabrica.newTransform(Transform.ENVELOPED, (TransformParameterSpec) null),
                        fabrica.newTransform(CanonicalizationMethod.INCLUSIVE, (TransformParameterSpec) null)), null, null);
        var info = fabrica.newSignedInfo(
                fabrica.newCanonicalizationMethod(CanonicalizationMethod.INCLUSIVE, semParametros),
                fabrica.newSignatureMethod(SignatureMethod.RSA_SHA1, null), List.of(referencia));
        var fabricaChave = fabrica.getKeyInfoFactory();
        var infoChave = fabricaChave.newKeyInfo(List.of(fabricaChave.newX509Data(List.of(certificado))));
        fabrica.newXMLSignature(info, infoChave)
                .sign(new DOMSignContext(chaves.getPrivate(), documento.getDocumentElement()));
    }

    private static String texto(Document documento) throws TransformerException {
        var fabrica = TransformerFactory.newInstance();
        fabrica.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        var transformador = fabrica.newTransformer();
        transformador.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "yes");
        var saida = new StringWriter();
        transformador.transform(new DOMSource(documento), new StreamResult(saida));
        return saida.toString();
    }

    private static Element filho(Element pai, String nome) {
        var e = pai.getOwnerDocument().createElementNS(NS, nome);
        pai.appendChild(e);
        return e;
    }

    /** Pares nome, valor, na ordem do esquema. */
    private static void campos(Element pai, Object... pares) {
        for (int i = 0; i < pares.length; i += 2) {
            filho(pai, (String) pares[i]).setTextContent(pares[i + 1].toString());
        }
    }

    private static String reais(long centavos) {
        return BigDecimal.valueOf(centavos, 2).toPlainString();
    }
}
