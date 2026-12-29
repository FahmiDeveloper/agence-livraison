package com.colisflow.config;

import com.colisflow.entity.*;
import com.colisflow.entity.enums.*;
import com.colisflow.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PickupAddressRepository pickupAddressRepository;
    private final ZoneRepository zoneRepository;
    private final ClientCustomPricingRepository customPricingRepository;
    private final ParcelRepository parcelRepository;
    private final ParcelStatusHistoryRepository historyRepository;
    private final PickupRequestRepository pickupRequestRepository;
    private final InvoiceRepository invoiceRepository;
    private final CashReconciliationRepository reconciliationRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            log.info("Base déjà initialisée — données existantes conservées.");
            return;
        }

        log.info("Initialisation des données de démonstration ColisFlow...");
        String pwd = passwordEncoder.encode("Password123!");

        // 1. Zones (24 gouvernorats)
        Map<String, Zone> zones = seedZones();

        // 2. Users (All roles)
        User admin = userRepository.save(User.builder()
                .email("admin@colisflow.tn").passwordHash(pwd).fullName("Mehdi Mansouri")
                .phone("71 100 100").role(Role.ADMIN).status(UserStatus.ACTIVE)
                .companyName("ColisFlow Express").build());

        User agent = userRepository.save(User.builder()
                .email("agent@colisflow.tn").passwordHash(pwd).fullName("Salma Gharbi")
                .phone("71 100 101").role(Role.AGENT).status(UserStatus.ACTIVE)
                .assignedZone("Hub Central Tunis").build());

        User livreur1 = userRepository.save(User.builder()
                .email("livreur1@colisflow.tn").passwordHash(pwd).fullName("Youssef Ben Amor")
                .phone("55 210 301").role(Role.LIVREUR).status(UserStatus.ACTIVE)
                .assignedZone("Grand Tunis").vehicleInfo("Renault Kangoo • 221 TU 4821").build());

        User livreur2 = userRepository.save(User.builder()
                .email("livreur2@colisflow.tn").passwordHash(pwd).fullName("Bilel Trabelsi")
                .phone("22 450 812").role(Role.LIVREUR).status(UserStatus.ACTIVE)
                .assignedZone("Sahel (Sousse / Monastir)").vehicleInfo("Peugeot Partner • 218 TU 9034").build());

        User livreur3 = userRepository.save(User.builder()
                .email("livreur3@colisflow.tn").passwordHash(pwd).fullName("Hatem Kallel")
                .phone("98 730 514").role(Role.LIVREUR).status(UserStatus.ACTIVE)
                .assignedZone("Sud (Sfax / Gabès)").vehicleInfo("Citroën Berlingo • 204 TU 3319").build());

        User client1 = userRepository.save(User.builder()
                .email("boutique@colisflow.tn").passwordHash(pwd).fullName("Ines Bouazizi")
                .phone("54 880 120").role(Role.CLIENT).status(UserStatus.ACTIVE)
                .companyName("Maison Élégance").taxId("1654321/B/M/000")
                .rib("08 104 0123456789012 45").bankName("BIAT")
                .vip(true).build());

        User client2 = userRepository.save(User.builder()
                .email("tech@colisflow.tn").passwordHash(pwd).fullName("Rami Haddad")
                .phone("29 330 440").role(Role.CLIENT).status(UserStatus.ACTIVE)
                .companyName("NovaTech Store").taxId("1829403/K/A/000")
                .rib("04 012 0987654321098 11").bankName("Attijari Bank")
                .vip(false).build());

        userRepository.save(User.builder()
                .email("nouveau@colisflow.tn").passwordHash(pwd).fullName("Amira Sassi")
                .phone("50 612 908").role(Role.CLIENT).status(UserStatus.PENDING)
                .companyName("Cosmétiques Bio Tunisie").taxId("1990124/N/P/000")
                .rib("10 001 0554433221100 88").bankName("STB")
                .vip(false).build());

        // 3. Pickup Addresses
        PickupAddress addr1 = pickupAddressRepository.save(PickupAddress.builder()
                .client(client1).label("Boutique Lac 2").address("Immeuble Le Crystal, Rue du Lac Malaren")
                .cityGovernorate("Tunis").postalCode("1053").contactName("Ines Bouazizi").contactPhone("54 880 120")
                .defaultAddress(true).build());

        pickupAddressRepository.save(PickupAddress.builder()
                .client(client1).label("Dépôt Charguia 1").address("Zone Industrielle Charguia 1, Hangar 14")
                .cityGovernorate("Ariana").postalCode("2035").contactName("Kais (Magasinier)").contactPhone("54 880 121")
                .defaultAddress(false).build());

        PickupAddress addr2 = pickupAddressRepository.save(PickupAddress.builder()
                .client(client2).label("Showroom Centre Urbain").address("12 Avenue Jean Jaurès, Centre Urbain Nord")
                .cityGovernorate("Tunis").postalCode("1082").contactName("Rami Haddad").contactPhone("29 330 440")
                .defaultAddress(true).build());

        // 4. Custom VIP pricing for Maison Élégance
        for (String zName : List.of("Tunis", "Ariana", "Ben Arous", "Manouba")) {
            customPricingRepository.save(ClientCustomPricing.builder()
                    .client(client1).zone(zones.get(zName))
                    .deliveryFee(new BigDecimal("5.500")).returnFee(new BigDecimal("2.000")).build());
        }

        // 5. Historical Invoice (PAID) & Cash Reconciliation
        Instant now = Instant.now();
        Invoice paidInvoice = invoiceRepository.save(Invoice.builder()
                .invoiceNumber("FAC-2026-0001").client(client1).createdBy(admin)
                .periodStart(LocalDate.now().minusDays(14)).periodEnd(LocalDate.now().minusDays(7))
                .totalDeliveredCount(3).totalReturnedCount(0)
                .totalCodCollected(new BigDecimal("395.000"))
                .totalDeliveryFees(new BigDecimal("18.000"))
                .totalReturnFees(BigDecimal.ZERO)
                .netPayable(new BigDecimal("377.000"))
                .status(InvoiceStatus.PAID)
                .paidAt(now.minus(5, ChronoUnit.DAYS))
                .paymentReference("VIR-BIAT-20260412-09")
                .notes("Virement hebdomadaire réglé")
                .build());

        CashReconciliation rec1 = reconciliationRepository.save(CashReconciliation.builder()
                .reference("RAP-2026-0001").courier(livreur1).agent(agent)
                .reconciliationDate(LocalDate.now().minusDays(3))
                .parcelCount(3)
                .expectedAmount(new BigDecimal("395.000"))
                .remittedAmount(new BigDecimal("395.000"))
                .discrepancyAmount(BigDecimal.ZERO)
                .status(ReconciliationStatus.BALANCED)
                .notes("Remise espèces exacte vérifiée au Hub Central")
                .build());

        // 6. Seed 26 realistic parcels across ALL lifecycle statuses
        record SeedParcel(String code, User client, PickupAddress addr, User courier, String zoneName,
                          String recName, String recPhone, String recAddr, String cod, double wt,
                          String desc, boolean fragile, boolean openable, ParcelStatus status,
                          int daysAgo, String reason, Integer reschedDays, boolean paidInv, boolean reconciled) {}

        List<SeedParcel> seeds = List.of(
                // EN_ATTENTE
                new SeedParcel("CF-2026-100001", client1, addr1, null, "Tunis", "Meriem Jaziri", "52 411 220", "18 Rue d'Irak, Lafayette", "125.000", 0.9, "Robe de soirée bordeaux T38", false, true, ParcelStatus.EN_ATTENTE, 0, null, null, false, false),
                new SeedParcel("CF-2026-100002", client1, addr1, null, "Sousse", "Nour Chaabane", "23 880 910", "Boulevard 14 Janvier, Khezama", "89.500", 0.6, "Sac à main cuir camel", false, true, ParcelStatus.EN_ATTENTE, 0, null, null, false, false),
                new SeedParcel("CF-2026-100003", client2, addr2, null, "Sfax", "Wassim Ben Salem", "97 102 334", "Route El Ain Km 2.5", "310.000", 1.8, "Écran Gaming 24\" IPS", true, false, ParcelStatus.EN_ATTENTE, 0, null, null, false, false),

                // RAMASSE
                new SeedParcel("CF-2026-100004", client1, addr1, livreur1, "Ariana", "Houda Ayari", "58 773 102", "Cité Ennasr 2, Av Hédi Nouira", "74.000", 0.5, "Coffret soins visage", true, true, ParcelStatus.RAMASSE, 1, null, null, false, false),
                new SeedParcel("CF-2026-100005", client2, addr2, livreur1, "Monastir", "Fares Khelifi", "26 901 445", "Rue de la République, Skanes", "145.000", 1.1, "Clavier mécanique RGB", true, true, ParcelStatus.RAMASSE, 1, null, null, false, false),

                // AU_DEPOT (ready for dispatch!)
                new SeedParcel("CF-2026-100006", client1, addr1, null, "Tunis", "Sarra Mahjoub", "53 190 882", "El Menzah 6, Rue Jaber Ibn Hayen", "165.000", 1.0, "Ensemble tailleur noir T40", false, true, ParcelStatus.AU_DEPOT, 1, null, null, false, false),
                new SeedParcel("CF-2026-100007", client2, addr2, null, "Nabeul", "Oussama Guesmi", "21 554 900", "Avenue Taieb Mhiri, Hammamet", "220.000", 1.4, "Écouteurs sans fil ANC", true, false, ParcelStatus.AU_DEPOT, 1, null, null, false, false),
                new SeedParcel("CF-2026-100008", client1, addr1, null, "Sousse", "Rim Dridi", "50 321 776", "Sahloul 3, Résidence Émeraude", "98.000", 0.7, "Parfum floral 100ml", true, false, ParcelStatus.AU_DEPOT, 1, null, null, false, false),
                new SeedParcel("CF-2026-100009", client2, addr2, null, "Bizerte", "Aymen Tlili", "99 441 208", "Corniche Bizerte, Imm Azur", "179.000", 2.2, "Routeur Wi-Fi 6 Dual Band", true, true, ParcelStatus.AU_DEPOT, 2, null, null, false, false),

                // EN_COURS_LIVRAISON (visible in Courier Mobile App!)
                new SeedParcel("CF-2026-100010", client1, addr1, livreur1, "Tunis", "Yasmine Belhaj", "55 601 234", "Montplaisir, Rue d'Afrique Imm 5", "112.000", 0.8, "Veste blazer beige T36", false, true, ParcelStatus.EN_COURS_LIVRAISON, 1, null, null, false, false),
                new SeedParcel("CF-2026-100011", client2, addr2, livreur1, "Ariana", "Skander Mejri", "29 884 112", "La Soukra, Rue des Oliviers 9", "249.000", 1.3, "Montre connectée Sport", true, true, ParcelStatus.EN_COURS_LIVRAISON, 1, null, null, false, false),
                new SeedParcel("CF-2026-100012", client1, addr1, livreur1, "Ben Arous", "Dorra Hamdi", "51 742 663", "El Mourouj 5, Av Principale", "68.000", 0.4, "Accessoires cheveux luxe", false, true, ParcelStatus.EN_COURS_LIVRAISON, 2, null, null, false, false),
                new SeedParcel("CF-2026-100013", client2, addr2, livreur2, "Sousse", "Ahmed Souissi", "24 110 905", "Centre Ville, Av Habib Bourguiba", "134.000", 1.0, "Souris gaming sans fil", true, true, ParcelStatus.EN_COURS_LIVRAISON, 1, null, null, false, false),
                new SeedParcel("CF-2026-100014", client1, addr1, livreur3, "Sfax", "Emna Triki", "98 602 441", "Sfax El Jadida, Imm Yasmine", "158.000", 1.2, "Bottes cuir noir T39", false, true, ParcelStatus.EN_COURS_LIVRAISON, 2, null, null, false, false),

                // REPORTE & INJOIGNABLE
                new SeedParcel("CF-2026-100015", client1, addr1, livreur1, "Tunis", "Khalil Zouari", "54 339 001", "La Marsa Plage, Rue de la Mosquée", "195.000", 1.0, "Coffret cadeau homme", true, false, ParcelStatus.REPORTE, 2, "Client en déplacement", 1, false, false),
                new SeedParcel("CF-2026-100016", client2, addr2, livreur2, "Monastir", "Rania Masmoudi", "27 665 412", "Cité Riadh, Monastir", "88.000", 0.6, "Hub USB-C 7-en-1", true, true, ParcelStatus.INJOIGNABLE, 2, null, null, false, false),

                // LIVRE (unreconciled COD cash in hand & uninvoiced!)
                new SeedParcel("CF-2026-100017", client1, addr1, livreur1, "Tunis", "Lina Ben Youssef", "55 991 200", "Mutuelleville, Rue Alain Savary", "145.000", 0.9, "Chemise soie crème T38", false, true, ParcelStatus.LIVRE, 0, null, null, false, false),
                new SeedParcel("CF-2026-100018", client2, addr2, livreur1, "Ariana", "Tarek Essid", "22 119 480", "Riadh El Andalous, Imm B4", "280.000", 1.5, "Disque SSD NVMe 1To", true, false, ParcelStatus.LIVRE, 0, null, null, false, false),
                new SeedParcel("CF-2026-100019", client1, addr1, livreur2, "Sousse", "Syrine Ferjani", "50 778 231", "Hammam Sousse, Av 2 Mars", "118.000", 0.7, "Foulard cachemire & broche", false, true, ParcelStatus.LIVRE, 1, null, null, false, false),
                new SeedParcel("CF-2026-100020", client2, addr2, livreur3, "Sfax", "Marwen Sellami", "96 551 008", "Route Teniour Km 4", "192.000", 2.0, "Webcam Full HD Pro", true, true, ParcelStatus.LIVRE, 2, null, null, false, false),
                new SeedParcel("CF-2026-100021", client1, addr1, livreur2, "Mahdia", "Olfa Baccouche", "25 332 109", "Zone Touristique Mahdia", "94.000", 0.5, "Sandales été dorées T37", false, true, ParcelStatus.LIVRE, 3, null, null, false, false),

                // RETOUR_EN_COURS & RETOURNE_EXPEDITEUR
                new SeedParcel("CF-2026-100022", client2, addr2, livreur3, "Gabès", "Hedi Boukhris", "92 800 341", "Centre Ville Gabès", "130.000", 1.1, "Batterie externe 20000mAh", true, true, ParcelStatus.RETOUR_EN_COURS, 3, "Refusé par le destinataire — commande changée d'avis", null, false, false),
                new SeedParcel("CF-2026-100023", client1, addr1, livreur2, "Sousse", "Nadia Gharbi", "53 912 440", "Kalaa Kebira, Centre", "76.000", 0.6, "Pull maille fine T42", false, true, ParcelStatus.RETOURNE_EXPEDITEUR, 4, "Taille ne convient pas", null, false, false),

                // PAYE (linked to paidInvoice & rec1!)
                new SeedParcel("CF-2026-100024", client1, addr1, livreur1, "Tunis", "Chaima Labidi", "55 120 887", "Les Berges du Lac 1", "150.000", 0.9, "Manteau laine anthracite", false, true, ParcelStatus.PAYE, 6, null, null, true, true),
                new SeedParcel("CF-2026-100025", client1, addr1, livreur1, "Ariana", "Cyrine Karoui", "21 445 670", "Ennasr 1, Résidence Jasmin", "110.000", 0.6, "Pochette soirée dorée", true, true, ParcelStatus.PAYE, 5, null, null, true, true),
                new SeedParcel("CF-2026-100026", client1, addr1, livreur1, "Ben Arous", "Rym Bouzid", "58 902 114", "Rades Méliane", "135.000", 0.8, "Coffret parfum Oriental", true, false, ParcelStatus.PAYE, 5, null, null, true, true)
        );

        for (SeedParcel s : seeds) {
            Zone z = zones.get(s.zoneName());
            BigDecimal delFee = s.client().isVip() && List.of("Tunis", "Ariana", "Ben Arous", "Manouba").contains(s.zoneName())
                    ? new BigDecimal("5.500") : z.getStandardDeliveryFee();
            BigDecimal retFee = s.client().isVip() && List.of("Tunis", "Ariana", "Ben Arous", "Manouba").contains(s.zoneName())
                    ? new BigDecimal("2.000") : z.getStandardReturnFee();
            BigDecimal cod = new BigDecimal(s.cod());
            BigDecimal net = (s.status() == ParcelStatus.RETOUR_EN_COURS || s.status() == ParcelStatus.RETOURNE_EXPEDITEUR)
                    ? retFee.negate() : cod.subtract(delFee);

            Instant created = now.minus(s.daysAgo(), ChronoUnit.DAYS).minus(2 + (s.code().hashCode() & 7), ChronoUnit.HOURS);

            Parcel p = Parcel.builder()
                    .trackingCode(s.code()).client(s.client()).pickupAddress(s.addr()).courier(s.courier())
                    .zone(z).cityGovernorate(z.getName())
                    .recipientName(s.recName()).recipientPhone(s.recPhone()).deliveryAddress(s.recAddr())
                    .codAmount(cod).deliveryFee(delFee).returnFee(retFee).netAmount(net)
                    .weightKg(BigDecimal.valueOf(s.wt())).description(s.desc())
                    .fragile(s.fragile()).openable(s.openable())
                    .status(s.status())
                    .rescheduledDate(s.reschedDays() != null ? LocalDate.now().plusDays(s.reschedDays()) : null)
                    .failureReason(s.reason())
                    .attemptCount((s.status() == ParcelStatus.REPORTE || s.status() == ParcelStatus.INJOIGNABLE) ? 1 : 0)
                    .pickedUpAt(s.status() != ParcelStatus.EN_ATTENTE ? created.plus(3, ChronoUnit.HOURS) : null)
                    .receivedAtHubAt(orderIndex(s.status()) >= 2 ? created.plus(6, ChronoUnit.HOURS) : null)
                    .assignedAt(s.courier() != null && orderIndex(s.status()) >= 3 ? created.plus(10, ChronoUnit.HOURS) : null)
                    .deliveredAt((s.status() == ParcelStatus.LIVRE || s.status() == ParcelStatus.PAYE) ? created.plus(16, ChronoUnit.HOURS) : null)
                    .returnedAt(s.status() == ParcelStatus.RETOURNE_EXPEDITEUR ? created.plus(24, ChronoUnit.HOURS) : null)
                    .paidAt(s.status() == ParcelStatus.PAYE ? now.minus(5, ChronoUnit.DAYS) : null)
                    .invoice(s.paidInv() ? paidInvoice : null)
                    .reconciliation(s.reconciled() ? rec1 : null)
                    .build();
            p = parcelRepository.save(p);

            // Realistic timestamped audit trail
            addHist(p, null, ParcelStatus.EN_ATTENTE, s.client(), "Colis créé sur le portail client", null, null, s.addr().getCityGovernorate(), created);
            if (orderIndex(s.status()) >= 1) {
                addHist(p, ParcelStatus.EN_ATTENTE, ParcelStatus.RAMASSE, s.courier() != null ? s.courier() : livreur1,
                        "Colis collecté chez l'expéditeur (scan QR)", null, null, s.addr().getCityGovernorate(), created.plus(3, ChronoUnit.HOURS));
            }
            if (orderIndex(s.status()) >= 2) {
                addHist(p, ParcelStatus.RAMASSE, ParcelStatus.AU_DEPOT, agent,
                        "Réceptionné et trié au Hub Central", null, null, "Hub Central ColisFlow", created.plus(6, ChronoUnit.HOURS));
            }
            if (orderIndex(s.status()) >= 3 && s.courier() != null) {
                addHist(p, ParcelStatus.AU_DEPOT, ParcelStatus.EN_COURS_LIVRAISON, agent,
                        "Affecté en tournée à " + s.courier().getFullName(), null, null, s.zoneName(), created.plus(10, ChronoUnit.HOURS));
            }
            if (s.status() == ParcelStatus.REPORTE) {
                addHist(p, ParcelStatus.EN_COURS_LIVRAISON, ParcelStatus.REPORTE, s.courier(),
                        "Livraison reportée à la demande du destinataire", s.reason(), p.getRescheduledDate(), s.zoneName(), created.plus(14, ChronoUnit.HOURS));
            } else if (s.status() == ParcelStatus.INJOIGNABLE) {
                addHist(p, ParcelStatus.EN_COURS_LIVRAISON, ParcelStatus.INJOIGNABLE, s.courier(),
                        "Destinataire injoignable après 2 appels", null, null, s.zoneName(), created.plus(14, ChronoUnit.HOURS));
            } else if (s.status() == ParcelStatus.LIVRE || s.status() == ParcelStatus.PAYE) {
                addHist(p, ParcelStatus.EN_COURS_LIVRAISON, ParcelStatus.LIVRE, s.courier(),
                        "Livré au destinataire — COD encaissé : " + cod + " DT", null, null, s.zoneName(), created.plus(16, ChronoUnit.HOURS));
            } else if (s.status() == ParcelStatus.RETOUR_EN_COURS) {
                addHist(p, ParcelStatus.EN_COURS_LIVRAISON, ParcelStatus.RETOUR_EN_COURS, s.courier(),
                        "Échec de livraison — retour vers dépôt", s.reason(), null, s.zoneName(), created.plus(16, ChronoUnit.HOURS));
            } else if (s.status() == ParcelStatus.RETOURNE_EXPEDITEUR) {
                addHist(p, ParcelStatus.EN_COURS_LIVRAISON, ParcelStatus.RETOUR_EN_COURS, s.courier(),
                        "Colis refusé — retour vers dépôt", s.reason(), null, s.zoneName(), created.plus(15, ChronoUnit.HOURS));
                addHist(p, ParcelStatus.RETOUR_EN_COURS, ParcelStatus.RETOURNE_EXPEDITEUR, agent,
                        "Colis restitué physiquement à l'expéditeur", s.reason(), null, s.addr().getCityGovernorate(), created.plus(24, ChronoUnit.HOURS));
            }
            if (s.status() == ParcelStatus.PAYE) {
                addHist(p, ParcelStatus.LIVRE, ParcelStatus.PAYE, admin,
                        "Montant net reversé sur facture FAC-2026-0001", null, null, "Comptabilité ColisFlow", now.minus(5, ChronoUnit.DAYS));
            }
        }

        // 7. Pickup Requests
        pickupRequestRepository.save(PickupRequest.builder()
                .code("PU-2026-0101").client(client1).pickupAddress(addr1)
                .requestedDate(LocalDate.now()).parcelCount(2)
                .notes("2 colis prêts à l'accueil boutique Lac 2")
                .status(PickupStatus.PENDING).build());

        pickupRequestRepository.save(PickupRequest.builder()
                .code("PU-2026-0102").client(client2).pickupAddress(addr2).assignedCourier(livreur1)
                .requestedDate(LocalDate.now()).parcelCount(1)
                .notes("Colis fragile — écran PC")
                .status(PickupStatus.ASSIGNED).build());

        auditLogRepository.save(AuditLog.builder()
                .actorId(admin.getId()).actorEmail(admin.getEmail()).actorRole("ADMIN")
                .action("SYSTEM_INIT").entityType("SYSTEM").entityId("SEED")
                .details("Base ColisFlow initialisée avec 24 zones, 8 utilisateurs et 26 colis de démonstration.")
                .build());

        log.info("Données de démonstration ColisFlow créées avec succès !");
    }

    private int orderIndex(ParcelStatus s) {
        return switch (s) {
            case EN_ATTENTE -> 0;
            case RAMASSE -> 1;
            case AU_DEPOT -> 2;
            default -> 3;
        };
    }

    private void addHist(Parcel p, ParcelStatus prev, ParcelStatus next, User actor, String note,
                         String reason, LocalDate resched, String location, Instant ts) {
        historyRepository.save(ParcelStatusHistory.builder()
                .parcel(p).previousStatus(prev).newStatus(next)
                .actor(actor).actorName(actor.getFullName()).actorRole(actor.getRole().name())
                .note(note).reason(reason).rescheduledDate(resched).location(location)
                .createdAt(ts).build());
    }

    private Map<String, Zone> seedZones() {
        record Z(String name, String region, String fee, String ret, int hrs) {}
        List<Z> list = List.of(
                new Z("Tunis", "Grand Tunis", "7.000", "3.000", 24),
                new Z("Ariana", "Grand Tunis", "7.000", "3.000", 24),
                new Z("Ben Arous", "Grand Tunis", "7.000", "3.000", 24),
                new Z("Manouba", "Grand Tunis", "7.500", "3.000", 24),
                new Z("Nabeul", "Nord-Est", "8.000", "3.500", 24),
                new Z("Zaghouan", "Nord-Est", "8.000", "3.500", 36),
                new Z("Bizerte", "Nord-Est", "8.000", "3.500", 24),
                new Z("Béja", "Nord-Ouest", "8.500", "4.000", 36),
                new Z("Jendouba", "Nord-Ouest", "8.500", "4.000", 48),
                new Z("Le Kef", "Nord-Ouest", "8.500", "4.000", 48),
                new Z("Siliana", "Nord-Ouest", "8.500", "4.000", 48),
                new Z("Sousse", "Sahel", "7.500", "3.000", 24),
                new Z("Monastir", "Sahel", "7.500", "3.000", 24),
                new Z("Mahdia", "Sahel", "8.000", "3.500", 24),
                new Z("Kairouan", "Centre", "8.000", "3.500", 36),
                new Z("Kasserine", "Centre", "8.500", "4.000", 48),
                new Z("Sidi Bouzid", "Centre", "8.500", "4.000", 48),
                new Z("Sfax", "Sud-Est", "7.500", "3.000", 24),
                new Z("Gabès", "Sud-Est", "8.500", "4.000", 36),
                new Z("Médenine", "Sud-Est", "9.000", "4.000", 48),
                new Z("Tataouine", "Sud-Est", "9.500", "4.500", 48),
                new Z("Gafsa", "Sud-Ouest", "9.000", "4.000", 48),
                new Z("Tozeur", "Sud-Ouest", "9.500", "4.500", 48),
                new Z("Kébili", "Sud-Ouest", "9.500", "4.500", 48)
        );
        Map<String, Zone> map = new LinkedHashMap<>();
        for (Z z : list) {
            Zone saved = zoneRepository.save(Zone.builder()
                    .name(z.name()).region(z.region())
                    .standardDeliveryFee(new BigDecimal(z.fee()))
                    .standardReturnFee(new BigDecimal(z.ret()))
                    .estimatedHours(z.hrs()).active(true).build());
            map.put(z.name(), saved);
        }
        return map;
    }
}
