package cl.jugandoensantiago.exploration.dto;
import cl.jugandoensantiago.exploration.domain.Location;
/** Contrato de punto compartido con el mapa Android. */
public record LocationDto(String id,String codigoQr,String nombre,String barrio,String descripcion,
 String categoria,double latitud,double longitud,boolean turistico,String videoTitulo,String videoUrl) {
 public static LocationDto from(Location p){return new LocationDto(p.getId(),p.getQrCode(),p.getName(),
  p.getNeighborhood(),p.getDescription(),p.getCategory(),p.getLatitude(),p.getLongitude(),
  p.isTourist(),p.getVideoTitle(),p.getVideoUrl());}
}