package com.colisflow.service;

import com.colisflow.dto.ParcelDtos.*;
import com.colisflow.entity.User;
import com.colisflow.entity.Zone;
import com.colisflow.exception.ApiException;
import com.colisflow.repository.ZoneRepository;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BulkImportService {

    private final ParcelService parcelService;
    private final ZoneRepository zoneRepository;
    private final AuditService auditService;

    @Transactional
    public BulkImportResult importFile(MultipartFile file, User actor, Long clientIdOverride) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("Veuillez sélectionner un fichier CSV ou Excel (.xlsx)");
        }

        String name = file.getOriginalFilename() != null ? file.getOriginalFilename().toLowerCase(Locale.ROOT) : "";
        List<Map<String, String>> rows;
        try {
            if (name.endsWith(".xlsx") || name.endsWith(".xls")) {
                rows = parseExcel(file.getInputStream());
            } else if (name.endsWith(".csv") || name.endsWith(".txt")) {
                rows = parseCsv(file.getInputStream());
            } else {
                throw ApiException.badRequest("Format non supporté. Utilisez un fichier .xlsx ou .csv");
            }
        } catch (IOException e) {
            throw ApiException.badRequest("Erreur de lecture du fichier : " + e.getMessage());
        }

        String batchCode = "LOT-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        Map<String, Zone> zoneMap = new HashMap<>();
        for (Zone z : zoneRepository.findAll()) {
            zoneMap.put(z.getName().toLowerCase(Locale.ROOT).trim(), z);
        }

        List<String> errors = new ArrayList<>();
        List<ParcelResponse> created = new ArrayList<>();

        int rowNum = 1;
        for (Map<String, String> row : rows) {
            rowNum++;
            try {
                String recipientName = getVal(row, "destinataire", "nom", "recipient_name", "name");
                String recipientPhone = getVal(row, "telephone", "téléphone", "tel", "phone", "recipient_phone");
                String address = getVal(row, "adresse", "address", "delivery_address");
                String city = getVal(row, "ville", "gouvernorat", "city", "zone", "city_governorate");
                String codStr = getVal(row, "cod", "montant", "cod_amount", "prix");
                String weightStr = getVal(row, "poids", "weight", "weight_kg");
                String desc = getVal(row, "description", "produit", "contenu");
                String fragileStr = getVal(row, "fragile");
                String openableStr = getVal(row, "ouvrable", "openable");
                String notes = getVal(row, "notes", "remarque", "commentaire");

                if (recipientName.isBlank() || recipientPhone.isBlank() || address.isBlank() || city.isBlank()) {
                    errors.add("Ligne " + rowNum + " : champs obligatoires manquants (destinataire, telephone, adresse, ville)");
                    continue;
                }

                Zone zone = zoneMap.get(city.toLowerCase(Locale.ROOT).trim());
                if (zone == null) {
                    errors.add("Ligne " + rowNum + " : ville/gouvernorat inconnu '" + city + "'");
                    continue;
                }

                BigDecimal cod = parseDecimal(codStr, BigDecimal.ZERO);
                BigDecimal weight = parseDecimal(weightStr, new BigDecimal("1.00"));
                boolean fragile = parseBoolean(fragileStr);
                boolean openable = parseBoolean(openableStr);

                ParcelResponse p = parcelService.createParcel(new CreateParcelRequest(
                        recipientName, recipientPhone, null, address,
                        zone.getId(), null, cod, weight, desc,
                        fragile, openable, notes, clientIdOverride
                ), actor, batchCode);
                created.add(p);
            } catch (Exception e) {
                errors.add("Ligne " + rowNum + " : " + e.getMessage());
            }
        }

        auditService.log(actor, "BULK_IMPORT", "BATCH", batchCode,
                created.size() + "/" + rows.size() + " colis importés (" + errors.size() + " erreurs)");

        return new BulkImportResult(batchCode, rows.size(), created.size(), errors.size(), errors, created);
    }

    public byte[] generateExcelTemplate() {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Modele_Colis");

            CellStyle headerStyle = wb.createCellStyle();
            Font font = wb.createFont();
            font.setBold(true);
            font.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(font);
            headerStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            String[] headers = {"destinataire", "telephone", "adresse", "ville", "cod", "poids", "description", "fragile", "ouvrable", "notes"};
            Row header = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(i, 5000);
            }

            // Sample rows
            String[][] samples = {
                    {"Amine Ben Ali", "55123456", "14 Avenue de la Liberté, Centre Ville", "Tunis", "85.000", "1.5", "Chaussures sport T42", "non", "oui", "Appeler avant livraison"},
                    {"Sonia Trabelsi", "22987654", "Résidence Les Jasmins, App 12", "Sousse", "140.500", "0.8", "Coffret parfum luxe", "oui", "non", "Fragile - manipuler avec soin"},
                    {"Karim Jebali", "98456123", "Route Gremda Km 3", "Sfax", "62.000", "2.0", "Accessoires informatiques", "non", "oui", ""}
            };
            for (int r = 0; r < samples.length; r++) {
                Row row = sheet.createRow(r + 1);
                for (int c = 0; c < samples[r].length; c++) {
                    row.createCell(c).setCellValue(samples[r][c]);
                }
            }

            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Erreur génération modèle Excel", e);
        }
    }

    public byte[] generateCsvTemplate() {
        String csv = "destinataire;telephone;adresse;ville;cod;poids;description;fragile;ouvrable;notes\n"
                + "Amine Ben Ali;55123456;14 Avenue de la Liberté;Tunis;85.000;1.5;Chaussures sport T42;non;oui;Appeler avant livraison\n"
                + "Sonia Trabelsi;22987654;Résidence Les Jasmins App 12;Sousse;140.500;0.8;Coffret parfum;oui;non;Fragile\n";
        return csv.getBytes(StandardCharsets.UTF_8);
    }

    private List<Map<String, String>> parseExcel(InputStream is) throws IOException {
        List<Map<String, String>> result = new ArrayList<>();
        try (Workbook wb = WorkbookFactory.create(is)) {
            Sheet sheet = wb.getSheetAt(0);
            DataFormatter formatter = new DataFormatter();
            Row headerRow = sheet.getRow(0);
            if (headerRow == null) return result;

            List<String> headers = new ArrayList<>();
            for (Cell cell : headerRow) {
                headers.add(formatter.formatCellValue(cell).trim().toLowerCase(Locale.ROOT));
            }

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;
                Map<String, String> map = new HashMap<>();
                boolean hasAny = false;
                for (int c = 0; c < headers.size(); c++) {
                    Cell cell = row.getCell(c);
                    String val = cell != null ? formatter.formatCellValue(cell).trim() : "";
                    if (!val.isBlank()) hasAny = true;
                    map.put(headers.get(c), val);
                }
                if (hasAny) result.add(map);
            }
        }
        return result;
    }

    private List<Map<String, String>> parseCsv(InputStream is) throws IOException {
        List<Map<String, String>> result = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String headerLine = br.readLine();
            if (headerLine == null) return result;
            headerLine = headerLine.replace("\uFEFF", "");
            String sep = headerLine.contains(";") ? ";" : ",";
            String[] headers = headerLine.split(sep, -1);
            for (int i = 0; i < headers.length; i++) {
                headers[i] = headers[i].trim().toLowerCase(Locale.ROOT).replace("\"", "");
            }

            String line;
            while ((line = br.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] cols = line.split(sep, -1);
                Map<String, String> map = new HashMap<>();
                for (int i = 0; i < headers.length; i++) {
                    String val = i < cols.length ? cols[i].trim().replace("\"", "") : "";
                    map.put(headers[i], val);
                }
                result.add(map);
            }
        }
        return result;
    }

    private String getVal(Map<String, String> row, String... keys) {
        for (String k : keys) {
            if (row.containsKey(k) && row.get(k) != null && !row.get(k).isBlank()) {
                return row.get(k).trim();
            }
        }
        return "";
    }

    private BigDecimal parseDecimal(String val, BigDecimal fallback) {
        if (val == null || val.isBlank()) return fallback;
        try {
            return new BigDecimal(val.replace(",", ".").replaceAll("[^0-9.]", ""));
        } catch (Exception e) {
            return fallback;
        }
    }

    private boolean parseBoolean(String val) {
        if (val == null) return false;
        String v = val.trim().toLowerCase(Locale.ROOT);
        return v.equals("oui") || v.equals("yes") || v.equals("true") || v.equals("1") || v.equals("x");
    }
}
