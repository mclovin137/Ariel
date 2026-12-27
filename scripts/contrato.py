#!/usr/bin/env python3
"""Entra como operador, cadastra o mínimo e confere tests/contrato/casos.json com scripts/verificar-contrato.py.

Uso: OPERADOR_SENHA=... contrato.py [URL]   (padrão: a base_url dos casos, que é o Caddy). Só grava dados sintéticos.
Para passar pelo Caddy, ARIEL_SEGREDO_FRONT leva o segredo que o Worker mandaria.
Caso com "sessao": true leva o cookie do operador; {cliente}, {embarque} e {cnpj} viram os valores cadastrados aqui.
"""
import datetime
import http.cookies
import json
import os
import pathlib
import subprocess
import sys
import tempfile
import time
import urllib.parse
import urllib.request

RAIZ = pathlib.Path(__file__).resolve().parent.parent
casos = json.loads((RAIZ / "tests/contrato/casos.json").read_text(encoding="utf-8"))
base = sys.argv[1] if len(sys.argv) > 1 else casos["base_url"]
if urllib.parse.urlsplit(base).hostname not in ("localhost", "127.0.0.1", "::1"):
    sys.exit("só alvo local: este script envia a senha do operador e grava dados")
origem = {"X-Ariel-Origem": os.environ["ARIEL_SEGREDO_FRONT"]} if "ARIEL_SEGREDO_FRONT" in os.environ else {}
biscoitos = {}


def cabecalhos():
    return {**origem, "Cookie": "; ".join(f"{n}={v}" for n, v in biscoitos.items()),
            "X-XSRF-TOKEN": biscoitos.get("XSRF-TOKEN", "")}


def chamar(metodo, caminho, corpo=None, tipo="application/json"):
    dados = None if corpo is None else (json.dumps(corpo) if tipo == "application/json" else urllib.parse.urlencode(corpo)).encode()
    pedido = urllib.request.Request(base + caminho, data=dados, method=metodo, headers={**cabecalhos(), "Content-Type": tipo})
    with urllib.request.urlopen(pedido, timeout=20) as r:
        for linha in r.headers.get_all("Set-Cookie") or []:
            for nome, valor in http.cookies.SimpleCookie(linha).items():
                biscoitos[nome] = valor.value
        texto = r.read()
        return json.loads(texto) if texto else None


chamar("GET", "/api/v1/csrf")
chamar("POST", "/api/v1/login", {"username": os.environ.get("OPERADOR_EMAIL", "operador@ariel.test"),
                              "password": os.environ["OPERADOR_SENHA"]}, "application/x-www-form-urlencoded")
chamar("GET", "/api/v1/csrf")

cnpj = f"CT{time.time_ns() // 1_000_000 % 10**10:010d}99"
hoje = datetime.date.today().isoformat()
cliente = chamar("POST", "/api/v1/clientes", {"cnpj": cnpj, "nome": "Loja do contrato"})["id"]
transportadora = chamar("POST", "/api/v1/transportadoras", {"cnpj": cnpj, "nome": "Transportadora do contrato"})["id"]
tabela = chamar("POST", "/api/v1/tabelas", {
    "transportadoraId": transportadora, "ufOrigem": "AC", "ufDestino": "AP", "inicio": hoje,
    "condicoes": {"freteMinimoCentavos": 0, "adValoremBp": 0, "grisBp": 0, "pedagio100kgCentavos": 0, "tdeCentavos": 0,
                  "prazoDiasUteis": 3}, "faixasCsv": "de_kg;ate_kg;valor_kg_centavos\n0;;95"})["id"]
chamar("POST", f"/api/v1/tabelas/{tabela}/publicacao")
cotacao = chamar("POST", "/api/v1/cotacoes", {"clienteId": cliente, "ufOrigem": "AC", "ufDestino": "AP", "pesoKg": 10,
                                            "cubagemDm3": 0, "valorNotaCentavos": 1000})
embarque = chamar("POST", "/api/v1/embarques", {
    "cotacaoId": cotacao["id"], "transportadoraId": transportadora, "justificativa": "contrato",
    "notas": [{"cnpjEmissor": cnpj, "serie": 1, "numero": 1}]})["id"]
chamar("PUT", f"/api/v1/preferencias?clienteId={cliente}",
       [{"fato": "ATRASO", "canal": "EMAIL", "destino": "contrato@ariel.test"}])

trocas = {'"{cliente}"': str(cliente), "{cliente}": str(cliente), "{embarque}": str(embarque), "{cnpj}": cnpj}
texto = json.dumps(casos, ensure_ascii=False)
for de, para in trocas.items():
    texto = texto.replace(de, para)
prontos = json.loads(texto)
for caso in prontos["casos"]:
    caso["cabecalhos"] = cabecalhos() if caso.pop("sessao", False) else origem
with tempfile.NamedTemporaryFile("w", suffix=".json", encoding="utf-8") as arquivo:
    json.dump(prontos, arquivo, ensure_ascii=False)
    arquivo.flush()
    sys.exit(subprocess.run([sys.executable, "-I", str(RAIZ / "scripts/verificar-contrato.py"), arquivo.name,
                             "--base-url", base]).returncode)
