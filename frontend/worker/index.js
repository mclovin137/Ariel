// Serve o Angular e repassa /api para a VM, na mesma origem: o cookie de login funciona sem CORS.
export default {
  async fetch(requisicao, env) {
    const url = new URL(requisicao.url);
    if (!url.pathname.startsWith('/api/')) return env.ASSETS.fetch(requisicao);

    const destino = new URL(url.pathname + url.search, env.API_ORIGEM);
    const repasse = new Request(destino, requisicao);
    // Prova ao Caddy que o pedido veio deste Worker e informa o endereço real de quem acessa.
    repasse.headers.set('X-Ariel-Origem', env.ARIEL_SEGREDO_FRONT);
    repasse.headers.set('X-Ariel-Ip', requisicao.headers.get('CF-Connecting-IP') ?? '');
    repasse.headers.delete('X-Forwarded-For');
    try {
      return await fetch(repasse, { redirect: 'manual' });
    } catch {
      return Response.json({ detail: 'O servidor está fora do ar. Tente de novo em instantes.' }, { status: 503 });
    }
  },
};
