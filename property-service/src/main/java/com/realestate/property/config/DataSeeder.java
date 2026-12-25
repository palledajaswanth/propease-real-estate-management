package com.realestate.property.config;

import com.realestate.property.entity.*;
import com.realestate.property.repository.PropertyRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    private final PropertyRepository propertyRepository;

    @Value("${app.upload-dir}")
    private String uploadDir;

    public DataSeeder(PropertyRepository propertyRepository) {
        this.propertyRepository = propertyRepository;
    }

    @Override
    public void run(String... args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        Path seedDir = Path.of(uploadDir, "seed").toAbsolutePath().normalize();
        Files.createDirectories(seedDir);

        // Seed 10 properties (including Vijayawada 2BHK apartments across Benz Circle, Patamata, Gunadala, Moghalrajpuram)
        seedProperty(
                seedDir, 1,
                2L, "AGENT", "Ravi Kumar", "9876543210", "Vijayawada Homes",
                "2BHK Modern Apartment in Benz Circle",
                "Well-ventilated 2BHK apartment near Benz Circle junction with covered car parking, lift, and 24x7 power backup.",
                PropertyType.APARTMENT, ListingType.SALE, 2, 1180.0, 5400000.0,
                "Lift, Covered Parking, Power Backup, CCTV, Water Supply",
                "Vijayawada", "Benz Circle", "Plot 14, MG Road Cross, Benz Circle", "520010",
                16.4971, 80.6542, new Color(25, 118, 210)
        );

        seedProperty(
                seedDir, 2,
                3L, "AGENT", "Priya Sharma", "9876543211", "Krishna Realty",
                "2BHK Semi-Furnished Apartment in Benz Circle",
                "Ready-to-move 2BHK flat for family rent in Benz Circle, walking distance to supermarkets and bus stop.",
                PropertyType.APARTMENT, ListingType.RENT, 2, 1120.0, 18000.0,
                "Lift, Bike & Car Parking, Modular Kitchen, Wardrobes, Security",
                "Vijayawada", "Benz Circle", "Flat 302, Sai Towers, Benz Circle", "520010",
                16.4985, 80.6558, new Color(0, 137, 123)
        );

        seedProperty(
                seedDir, 3,
                2L, "AGENT", "Ravi Kumar", "9876543210", "Vijayawada Homes",
                "2BHK Spacious Flat in Patamata",
                "East-facing 2BHK apartment in a peaceful Patamata residential lane with good natural light.",
                PropertyType.APARTMENT, ListingType.SALE, 2, 1220.0, 4850000.0,
                "Lift, Car Parking, Solar Water Heater, Intercom",
                "Vijayawada", "Patamata", "Flat 204, Sri Krishna Residency, Patamata", "520010",
                16.4932, 80.6654, new Color(94, 53, 177)
        );

        seedProperty(
                seedDir, 4,
                4L, "OWNER", "Suresh Reddy", "9876543212", null,
                "2BHK Family Apartment in Patamata",
                "Owner-listed 2BHK apartment for rent in Patamata near schools and hospitals.",
                PropertyType.APARTMENT, ListingType.RENT, 2, 1080.0, 15500.0,
                "Car Parking, Balcony, 24hr Water, Watchman",
                "Vijayawada", "Patamata", "Door No 44-1-18, NTR Colony, Patamata", "520010",
                16.4945, 80.6670, new Color(46, 125, 50)
        );

        seedProperty(
                seedDir, 5,
                3L, "AGENT", "Priya Sharma", "9876543211", "Krishna Realty",
                "2BHK Hill View Apartment in Gunadala",
                "2BHK apartment with scenic Gunadala hill view, gated security, and children play area.",
                PropertyType.APARTMENT, ListingType.SALE, 2, 1150.0, 4500000.0,
                "Lift, Gated Security, Play Area, Car Parking, Power Backup",
                "Vijayawada", "Gunadala", "Flat 401, Hill Crest Apartments, Gunadala", "520004",
                16.5194, 80.6612, new Color(230, 81, 0)
        );

        seedProperty(
                seedDir, 6,
                2L, "AGENT", "Ravi Kumar", "9876543210", "Vijayawada Homes",
                "2BHK Newly Painted Flat in Moghalrajpuram",
                "Freshly painted 2BHK apartment for rent in Moghalrajpuram close to colleges and Siddhartha Nagar.",
                PropertyType.APARTMENT, ListingType.RENT, 2, 1100.0, 16500.0,
                "Lift, Parking, AC Points, Inverter Ready",
                "Vijayawada", "Moghalrajpuram", "Flat 102, Srinivasa Enclave, Moghalrajpuram", "520010",
                16.5062, 80.6480, new Color(2, 119, 189)
        );

        seedProperty(
                seedDir, 7,
                4L, "OWNER", "Suresh Reddy", "9876543212", null,
                "2BHK Prime Apartment in Moghalrajpuram",
                "Spacious 2BHK flat for sale in Moghalrajpuram with granite flooring and teak wood main door.",
                PropertyType.APARTMENT, ListingType.SALE, 2, 1250.0, 5800000.0,
                "Covered Parking, Lift, Power Backup, Rainwater Harvesting",
                "Vijayawada", "Moghalrajpuram", "Flat 501, Brindavan Heights, Moghalrajpuram", "520010",
                16.5075, 80.6495, new Color(194, 24, 91)
        );

        seedProperty(
                seedDir, 8,
                2L, "AGENT", "Ravi Kumar", "9876543210", "Vijayawada Homes",
                "3BHK Independent House in Kanuru",
                "Newly built 3BHK independent house with spacious terrace and double parking in Kanuru.",
                PropertyType.HOUSE, ListingType.SALE, 3, 1850.0, 8500000.0,
                "Private Terrace, Double Parking, Borewell, Garden",
                "Vijayawada", "Kanuru", "Plot 28, Teachers Colony, Kanuru", "520007",
                16.4910, 80.6920, new Color(69, 90, 100)
        );

        seedProperty(
                seedDir, 9,
                3L, "AGENT", "Priya Sharma", "9876543211", "Krishna Realty",
                "4BHK Luxury Duplex Villa in Tadepalli",
                "Gated community 4BHK duplex villa with clubhouse access, swimming pool, and landscaped garden.",
                PropertyType.VILLA, ListingType.SALE, 4, 2900.0, 14500000.0,
                "Clubhouse, Swimming Pool, Gym, 24x7 Security, Lawn",
                "Vijayawada", "Tadepalli", "Villa 12, Green Meadows, Tadepalli", "522501",
                16.4792, 80.6063, new Color(106, 27, 154)
        );

        seedProperty(
                seedDir, 10,
                4L, "OWNER", "Suresh Reddy", "9876543212", null,
                "240 Sq Yd Residential Plot in Poranki",
                "CRDA approved residential plot on 40-feet wide BT road in fast-growing Poranki area.",
                PropertyType.PLOT, ListingType.SALE, 0, 2160.0, 4200000.0,
                "40ft BT Road, Compound Wall, Street Lights, Clear Title",
                "Vijayawada", "Poranki", "Survey No 114, Main Road, Poranki", "521137",
                16.4805, 80.7082, new Color(121, 85, 72)
        );
    }

    private void seedProperty(Path seedDir, int index,
                              Long ownerId, String ownerRole, String ownerName, String ownerPhone, String agencyName,
                              String title, String description,
                              PropertyType propertyType, ListingType listingType, int bhk, double areaSqft, double price,
                              String amenities, String city, String locality, String address, String pincode,
                              double latitude, double longitude, Color themeColor) {
        if (propertyRepository.existsByTitle(title)) {
            return;
        }

        Property p = new Property();
        p.setOwnerId(ownerId);
        p.setOwnerRole(ownerRole);
        p.setOwnerName(ownerName);
        p.setOwnerPhone(ownerPhone);
        p.setAgencyName(agencyName);
        p.setTitle(title);
        p.setDescription(description);
        p.setPropertyType(propertyType);
        p.setListingType(listingType);
        p.setBhk(bhk);
        p.setAreaSqft(areaSqft);
        p.setPrice(price);
        p.setAmenities(amenities);
        p.setStatus(PropertyStatus.AVAILABLE);
        p.setCity(city);
        p.setLocality(locality);
        p.setAddress(address);
        p.setPincode(pincode);
        p.setLatitude(latitude);
        p.setLongitude(longitude);

        String file1 = "prop_" + index + "_1.png";
        String file2 = "prop_" + index + "_2.png";
        createPlaceholderImage(seedDir.resolve(file1).toFile(), title, locality + ", " + city, "Exterior View", themeColor);
        createPlaceholderImage(seedDir.resolve(file2).toFile(), title, propertyType + " | " + listingType, "Interior View", themeColor.darker());

        PropertyImage img1 = new PropertyImage();
        img1.setProperty(p);
        img1.setFileName(file1);
        img1.setImageUrl("/uploads/seed/" + file1);
        img1.setDisplayOrder(1);

        PropertyImage img2 = new PropertyImage();
        img2.setProperty(p);
        img2.setFileName(file2);
        img2.setImageUrl("/uploads/seed/" + file2);
        img2.setDisplayOrder(2);

        p.setImages(List.of(img1, img2));
        propertyRepository.save(p);
    }

    private void createPlaceholderImage(File outputFile, String line1, String line2, String badge, Color bgColor) {
        if (outputFile.exists()) {
            return;
        }
        try {
            int width = 800;
            int height = 500;
            BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Background gradient
            GradientPaint gp = new GradientPaint(0, 0, bgColor, width, height, bgColor.darker().darker());
            g.setPaint(gp);
            g.fillRect(0, 0, width, height);

            // Simple house silhouette graphic
            g.setColor(new Color(255, 255, 255, 45));
            int[] roofX = {300, 400, 500};
            int[] roofY = {200, 110, 200};
            g.fillPolygon(roofX, roofY, 3);
            g.fillRect(325, 200, 150, 110);
            g.setColor(bgColor);
            g.fillRect(380, 245, 40, 65);

            // Badge
            g.setColor(new Color(255, 255, 255, 220));
            g.fillRoundRect(30, 30, 170, 38, 12, 12);
            g.setColor(bgColor.darker());
            g.setFont(new Font("SansSerif", Font.BOLD, 18));
            g.drawString(badge, 48, 55);

            // Text labels
            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.BOLD, 28));
            String clipped = line1.length() > 42 ? line1.substring(0, 42) + "..." : line1;
            g.drawString(clipped, 40, 395);

            g.setColor(new Color(230, 240, 255));
            g.setFont(new Font("SansSerif", Font.PLAIN, 22));
            g.drawString(line2, 40, 435);

            g.dispose();
            ImageIO.write(image, "png", outputFile);
        } catch (Exception ignored) {
        }
    }
}
