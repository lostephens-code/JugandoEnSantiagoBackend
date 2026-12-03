package cl.jugandoensantiago.exploration.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Punto georreferenciado que se visita al escanear su QR. */
@Entity
@Table(name = "santiago_locations")
public class Location {
    @Id
    private String id;
    @Column(nullable = false, unique = true, length = 48)
    private String qrCode;
    @Column(nullable = false, length = 120)
    private String name;
    @Column(nullable = false, length = 100)
    private String neighborhood;
    @Column(nullable = false, length = 600)
    private String description;
    @Column(nullable = false, length = 80)
    private String category;
    @Column(nullable = false)
    private double latitude;
    @Column(nullable = false)
    private double longitude;
    @Column(nullable = false)
    private boolean tourist;
    @Column(nullable = false, length = 120)
    private String videoTitle;
    @Column(nullable = false, length = 700)
    private String videoUrl;

    protected Location() {}

    public Location(String id, String qrCode, String name, String neighborhood, String description,
                    String category, double latitude, double longitude, boolean tourist,
                    String videoTitle, String videoUrl) {
        this.id = id;
        this.qrCode = qrCode;
        this.name = name;
        this.neighborhood = neighborhood;
        this.description = description;
        this.category = category;
        this.latitude = latitude;
        this.longitude = longitude;
        this.tourist = tourist;
        this.videoTitle = videoTitle;
        this.videoUrl = videoUrl;
    }

    public String getId() { return id; }
    public String getQrCode() { return qrCode; }
    public String getName() { return name; }
    public String getNeighborhood() { return neighborhood; }
    public String getDescription() { return description; }
    public String getCategory() { return category; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public boolean isTourist() { return tourist; }
    public String getVideoTitle() { return videoTitle; }
    public String getVideoUrl() { return videoUrl; }
}