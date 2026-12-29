package lat.redu.club;

public record ClubResumen(Long id, String nombre, String logoUrl) {
    public static ClubResumen de(Club c) {
        return new ClubResumen(c.getId(), c.getNombre(), c.getLogoUrl());
    }
}
