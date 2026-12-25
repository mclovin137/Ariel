package br.ariel.roteirizacao.dominio;

public record Cidade(String sigla, String nome, double latitude, double longitude) {

    private static final double RAIO_TERRA_M = 6_371_000;

    /** Linha reta pela fórmula de haversine, em metros. */
    public double metrosAte(Cidade outra) {
        double dLat = Math.toRadians(outra.latitude - latitude);
        double dLon = Math.toRadians(outra.longitude - longitude);
        double a = Math.pow(Math.sin(dLat / 2), 2) + Math.cos(Math.toRadians(latitude))
                * Math.cos(Math.toRadians(outra.latitude)) * Math.pow(Math.sin(dLon / 2), 2);
        return 2 * RAIO_TERRA_M * Math.asin(Math.min(1, Math.sqrt(a)));
    }
}
