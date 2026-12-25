package br.ariel.contratacao.dominio;

/** Código do IBGE da UF e da capital. O CT-e simulado usa a capital como município. */
public enum Uf {
    RO(11, "Porto Velho", 1100205), AC(12, "Rio Branco", 1200401), AM(13, "Manaus", 1302603),
    RR(14, "Boa Vista", 1400100), PA(15, "Belém", 1501402), AP(16, "Macapá", 1600303),
    TO(17, "Palmas", 1721000), MA(21, "São Luís", 2111300), PI(22, "Teresina", 2211001),
    CE(23, "Fortaleza", 2304400), RN(24, "Natal", 2408102), PB(25, "João Pessoa", 2507507),
    PE(26, "Recife", 2611606), AL(27, "Maceió", 2704302), SE(28, "Aracaju", 2800308),
    BA(29, "Salvador", 2927408), MG(31, "Belo Horizonte", 3106200), ES(32, "Vitória", 3205309),
    RJ(33, "Rio de Janeiro", 3304557), SP(35, "São Paulo", 3550308), PR(41, "Curitiba", 4106902),
    SC(42, "Florianópolis", 4205407), RS(43, "Porto Alegre", 4314902), MS(50, "Campo Grande", 5002704),
    MT(51, "Cuiabá", 5103403), GO(52, "Goiânia", 5208707), DF(53, "Brasília", 5300108);

    public final int codigo;
    public final String capital;
    public final int codigoCapital;

    Uf(int codigo, String capital, int codigoCapital) {
        this.codigo = codigo;
        this.capital = capital;
        this.codigoCapital = codigoCapital;
    }

    public static Uf de(String sigla) {
        try {
            return valueOf(sigla);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("UF desconhecida: use a sigla de um estado", e);
        }
    }
}
