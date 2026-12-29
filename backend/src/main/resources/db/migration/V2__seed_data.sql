-- ============================================================================
-- ColisFlow - Données de démonstration (V2__seed_data.sql)
-- Tous les comptes utilisent le mot de passe : Demo1234!
-- ============================================================================

INSERT INTO users (id, email, password_hash, full_name, phone, role, status, company_name, tax_id, rib, bank_name, assigned_zone, vehicle_info, is_vip, avatar_initials) VALUES
(1, 'admin@colisflow.tn',  '$2a$10$mrUSnDdyh0eqywtSpeGbyOiYtnzFRIRmyIOxzMOqcC/pxfvdtG3xe', 'Amine Ben Salem', '+216 22 100 100', 'ADMIN',   'ACTIVE',  'ColisFlow Express', '1234567/A/M/000', NULL, NULL, NULL, NULL, FALSE, 'AB'),
(2, 'agent@colisflow.tn',  '$2a$10$mrUSnDdyh0eqywtSpeGbyOiYtnzFRIRmyIOxzMOqcC/pxfvdtG3xe', 'Sonia Trabelsi',  '+216 22 200 200', 'AGENT',   'ACTIVE',  NULL, NULL, NULL, NULL, 'Dépôt central', NULL, FALSE, 'ST'),
(3, 'livreur@colisflow.tn','$2a$10$mrUSnDdyh0eqywtSpeGbyOiYtnzFRIRmyIOxzMOqcC/pxfvdtG3xe', 'Karim Jlassi',    '+216 22 300 300', 'LIVREUR', 'ACTIVE',  NULL, NULL, NULL, NULL, 'Tunis', 'Fourgonnette 123 TN 4567', FALSE, 'KJ'),
(4, 'client@colisflow.tn', '$2a$10$mrUSnDdyh0eqywtSpeGbyOiYtnzFRIRmyIOxzMOqcC/pxfvdtG3xe', 'Nour Bouazizi',   '+216 22 400 400', 'CLIENT',  'ACTIVE',  'Boutique Nour', '9876543/B/M/000', 'TN59 1000 1234 5678 9012 3456 78', 'BIAT', NULL, NULL, TRUE, 'NB'),
(5, 'livreur2@colisflow.tn','$2a$10$mrUSnDdyh0eqywtSpeGbyOiYtnzFRIRmyIOxzMOqcC/pxfvdtG3xe','Mehdi Kacem',     '+216 22 300 301', 'LIVREUR', 'ACTIVE',  NULL, NULL, NULL, NULL, 'Sfax', 'Utilitaire 456 TN 7890', FALSE, 'MK'),
(6, 'prospect@colisflow.tn','$2a$10$mrUSnDdyh0eqywtSpeGbyOiYtnzFRIRmyIOxzMOqcC/pxfvdtG3xe','Youssef Gharbi',  '+216 22 500 500', 'CLIENT',  'PENDING', 'Atlas Tech', '5555555/C/M/000', 'TN59 2000 9876 5432 1098 7654 32', 'Attijari Bank', NULL, NULL, FALSE, 'YG');

INSERT INTO zones (id, name, region, standard_delivery_fee, standard_return_fee, estimated_hours, active) VALUES
(1, 'Tunis',      'Grand Tunis',  7.000, 3.000, 24, TRUE),
(2, 'Sfax',       'Sfax',         9.000, 4.000, 36, TRUE),
(3, 'Sousse',     'Sousse',       8.000, 3.500, 24, TRUE),
(4, 'Monastir',   'Monastir',     8.000, 3.500, 24, TRUE),
(5, 'Nabeul',     'Cap Bon',      7.500, 3.000, 24, TRUE),
(6, 'Bizerte',    'Bizerte',      8.000, 3.000, 24, TRUE),
(7, 'Gabès',      'Sud',         11.000, 5.000, 48, TRUE);

INSERT INTO client_custom_pricing (id, client_id, zone_id, delivery_fee, return_fee) VALUES
(1, 4, 1, 5.500, 2.500);

INSERT INTO pickup_addresses (id, client_id, label, address, city_governorate, postal_code, contact_name, contact_phone, is_default) VALUES
(1, 4, 'Boutique centre-ville', '12 Avenue Habib Bourguiba', 'Tunis', '1000', 'Nour Bouazizi', '+216 22 400 400', TRUE),
(2, 4, 'Entrepôt La Marsa',     'Zone Industrielle La Marsa, Lot 24', 'Tunis', '2070', 'Ali Mansouri', '+216 22 401 401', FALSE);

INSERT INTO pickup_requests (id, code, client_id, pickup_address_id, assigned_courier_id, requested_date, parcel_count, notes, status, collected_at) VALUES
(1, 'RAM-2026-0001', 4, 1, 3, CURRENT_DATE, 3, 'Colis prêts en boutique avant 14h', 'ASSIGNED', NULL),
(2, 'RAM-2026-0002', 4, 2, NULL, CURRENT_DATE + 1, 2, 'Collecte entrepôt', 'PENDING', NULL),
(3, 'RAM-2026-0000', 4, 1, 3, CURRENT_DATE - 2, 4, 'Ramassage hebdomadaire', 'COLLECTED', NOW() - INTERVAL '2 days');

INSERT INTO parcels (
  id, tracking_code, client_id, courier_id, pickup_address_id, zone_id, city_governorate,
  recipient_name, recipient_phone, recipient_alt_phone, delivery_address, cod_amount,
  delivery_fee, return_fee, net_amount, weight_kg, description, is_fragile, is_openable,
  notes, status, rescheduled_date, failure_reason, attempt_count, batch_code,
  picked_up_at, received_at_hub_at, assigned_at, delivered_at, paid_at, created_at, updated_at
) VALUES
(1, 'CF-2026-000101', 4, 3, 1, 1, 'Tunis', 'Sami Ferchichi', '+216 98 111 222', '+216 22 111 222', '15 Rue de Marseille, Tunis', 85.000, 5.500, 2.500, 79.500, 1.20, 'Commande vestimentaire', FALSE, TRUE, 'Appeler avant livraison', 'LIVRE', NULL, NULL, 1, NULL, NOW() - INTERVAL '3 days', NOW() - INTERVAL '3 days' + INTERVAL '3 hours', NOW() - INTERVAL '2 days', NOW() - INTERVAL '2 days' + INTERVAL '4 hours', NULL, NOW() - INTERVAL '3 days', NOW() - INTERVAL '2 days'),
(2, 'CF-2026-000102', 4, 3, 1, 1, 'Tunis', 'Ines Ben Ali', '+216 98 333 444', NULL, '8 Avenue de la Liberté, Tunis', 142.500, 5.500, 2.500, 137.000, 0.80, 'Accessoires', TRUE, FALSE, NULL, 'EN_COURS_LIVRAISON', NULL, NULL, 0, NULL, NOW() - INTERVAL '2 days', NOW() - INTERVAL '2 days' + INTERVAL '2 hours', NOW() - INTERVAL '1 day', NULL, NULL, NOW() - INTERVAL '2 days', NOW() - INTERVAL '1 day'),
(3, 'CF-2026-000103', 4, 3, 1, 3, 'Sousse', 'Slim Chaabane', '+216 98 555 666', NULL, 'Rue du 14 Janvier, Sousse', 60.000, 8.000, 3.500, 52.000, 2.50, 'Pièces électroniques', TRUE, FALSE, 'Fragile', 'AU_DEPOT', NULL, NULL, 0, NULL, NOW() - INTERVAL '1 day', NOW() - INTERVAL '12 hours', NULL, NULL, NULL, NOW() - INTERVAL '2 days', NOW() - INTERVAL '12 hours'),
(4, 'CF-2026-000104', 4, 3, 1, 1, 'Tunis', 'Rania Ghedira', '+216 98 777 888', NULL, '32 Rue Alain Savary, Tunis', 210.000, 5.500, 2.500, 204.500, 1.00, 'Équipement maison', FALSE, TRUE, NULL, 'REPORTE', CURRENT_DATE + 2, NULL, 1, NULL, NOW() - INTERVAL '2 days', NOW() - INTERVAL '2 days' + INTERVAL '4 hours', NOW() - INTERVAL '1 day', NULL, NULL, NOW() - INTERVAL '2 days', NOW() - INTERVAL '6 hours'),
(5, 'CF-2026-000105', 4, NULL, 1, 5, 'Nabeul', 'Houcine Zouari', '+216 98 999 111', NULL, 'Avenue Farhat Hached, Nabeul', 45.000, 7.500, 3.000, 37.500, 0.50, 'Livres', FALSE, FALSE, NULL, 'EN_ATTENTE', NULL, NULL, 0, 'LOT-2026-A', NULL, NULL, NULL, NULL, NULL, NOW() - INTERVAL '1 day', NOW() - INTERVAL '1 day'),
(6, 'CF-2026-000106', 4, 3, 1, 1, 'Tunis', 'Majdi Boukhris', '+216 98 222 333', NULL, 'Cité El Menzah 6, Tunis', 120.000, 5.500, 2.500, 114.500, 1.80, 'Chaussures', FALSE, TRUE, NULL, 'INJOIGNABLE', NULL, 'Téléphone éteint', 2, NULL, NOW() - INTERVAL '3 days', NOW() - INTERVAL '3 days' + INTERVAL '2 hours', NOW() - INTERVAL '2 days', NULL, NULL, NOW() - INTERVAL '3 days', NOW() - INTERVAL '1 day'),
(7, 'CF-2026-000107', 4, 3, 2, 1, 'Tunis', 'Nadia Mansouri', '+216 98 444 555', NULL, '7 Rue du Lac Windermere, Tunis', 95.000, 5.500, 2.500, 89.500, 0.90, 'Cadeau', TRUE, TRUE, NULL, 'PAYE', NULL, NULL, 1, NULL, NOW() - INTERVAL '6 days', NOW() - INTERVAL '6 days' + INTERVAL '2 hours', NOW() - INTERVAL '5 days', NOW() - INTERVAL '5 days' + INTERVAL '3 hours', NOW() - INTERVAL '1 day', NOW() - INTERVAL '6 days', NOW() - INTERVAL '1 day'),
(8, 'CF-2026-000108', 4, 3, 1, 1, 'Tunis', 'Firas Karray', '+216 98 666 777', NULL, '19 Avenue Mohamed V, Tunis', 74.000, 5.500, 2.500, 68.500, 1.10, 'Vêtements', FALSE, TRUE, NULL, 'RETOUR_EN_COURS', NULL, 'Destinataire a refusé le colis', 1, NULL, NOW() - INTERVAL '4 days', NOW() - INTERVAL '4 days' + INTERVAL '3 hours', NOW() - INTERVAL '3 days', NULL, NULL, NOW() - INTERVAL '4 days', NOW() - INTERVAL '1 day'),
(9, 'CF-2026-000109', 4, 3, 1, 1, 'Tunis', 'Emna Jebali', '+216 98 888 999', NULL, '4 Rue de Rome, Tunis', 33.000, 5.500, 2.500, 27.500, 0.40, 'Accessoires', FALSE, FALSE, NULL, 'RAMASSE', NULL, NULL, 0, 'LOT-2026-A', NOW() - INTERVAL '5 hours', NULL, NULL, NULL, NULL, NOW() - INTERVAL '1 day', NOW() - INTERVAL '5 hours'),
(10, 'CF-2026-000110', 4, 5, 2, 2, 'Sfax', 'Walid Haddad', '+216 98 101 010', NULL, 'Route de l Aéroport, Sfax', 250.000, 9.000, 4.000, 241.000, 3.20, 'Matériel professionnel', TRUE, FALSE, NULL, 'LIVRE', NULL, NULL, 1, NULL, NOW() - INTERVAL '5 days', NOW() - INTERVAL '5 days' + INTERVAL '5 hours', NOW() - INTERVAL '4 days', NOW() - INTERVAL '4 days' + INTERVAL '6 hours', NULL, NOW() - INTERVAL '5 days', NOW() - INTERVAL '4 days'),
(11, 'CF-2026-000111', 4, NULL, 1, 4, 'Monastir', 'Amira Slim', '+216 98 202 020', NULL, 'Avenue de l Indépendance, Monastir', 58.000, 8.000, 3.500, 50.000, 0.70, 'Articles ménagers', FALSE, TRUE, NULL, 'EN_ATTENTE', NULL, NULL, 0, 'LOT-2026-B', NULL, NULL, NULL, NULL, NULL, NOW() - INTERVAL '6 hours', NOW() - INTERVAL '6 hours'),
(12, 'CF-2026-000112', 4, 3, 1, 1, 'Tunis', 'Bilel Torjmen', '+216 98 303 030', NULL, '14 Rue Al Manar, Tunis', 115.000, 5.500, 2.500, 109.500, 1.50, 'Électronique', TRUE, TRUE, NULL, 'RETOURNE_EXPEDITEUR', NULL, 'Adresse erronée', 2, NULL, NOW() - INTERVAL '7 days', NOW() - INTERVAL '7 days' + INTERVAL '2 hours', NOW() - INTERVAL '6 days', NULL, NULL, NOW() - INTERVAL '7 days', NOW() - INTERVAL '3 days');

INSERT INTO parcel_status_history (id, parcel_id, previous_status, new_status, actor_id, actor_name, actor_role, note, reason, rescheduled_date, location, created_at) VALUES
(1, 1, NULL, 'EN_ATTENTE', 4, 'Nour Bouazizi', 'CLIENT', 'Colis créé depuis le portail', NULL, NULL, 'Tunis', NOW() - INTERVAL '3 days'),
(2, 1, 'EN_ATTENTE', 'RAMASSE', 3, 'Karim Jlassi', 'LIVREUR', 'Ramassage effectué en boutique', NULL, NULL, 'Boutique Nour', NOW() - INTERVAL '3 days' + INTERVAL '1 hour'),
(3, 1, 'RAMASSE', 'AU_DEPOT', 2, 'Sonia Trabelsi', 'AGENT', 'Réception au dépôt', NULL, NULL, 'Dépôt central', NOW() - INTERVAL '3 days' + INTERVAL '3 hours'),
(4, 1, 'AU_DEPOT', 'EN_COURS_LIVRAISON', 2, 'Sonia Trabelsi', 'AGENT', 'Assigné à Karim Jlassi', NULL, NULL, 'Dépôt central', NOW() - INTERVAL '2 days'),
(5, 1, 'EN_COURS_LIVRAISON', 'LIVRE', 3, 'Karim Jlassi', 'LIVREUR', 'COD encaissé : 85.000 DT', NULL, NULL, 'Tunis', NOW() - INTERVAL '2 days' + INTERVAL '4 hours'),
(6, 2, NULL, 'EN_ATTENTE', 4, 'Nour Bouazizi', 'CLIENT', 'Colis créé depuis le portail', NULL, NULL, 'Tunis', NOW() - INTERVAL '2 days'),
(7, 2, 'EN_ATTENTE', 'RAMASSE', 3, 'Karim Jlassi', 'LIVREUR', NULL, NULL, NULL, 'Boutique Nour', NOW() - INTERVAL '2 days' + INTERVAL '1 hour'),
(8, 2, 'RAMASSE', 'AU_DEPOT', 2, 'Sonia Trabelsi', 'AGENT', NULL, NULL, NULL, 'Dépôt central', NOW() - INTERVAL '2 days' + INTERVAL '2 hours'),
(9, 2, 'AU_DEPOT', 'EN_COURS_LIVRAISON', 2, 'Sonia Trabelsi', 'AGENT', NULL, NULL, NULL, 'Dépôt central', NOW() - INTERVAL '1 day'),
(10, 3, NULL, 'EN_ATTENTE', 4, 'Nour Bouazizi', 'CLIENT', 'Import en masse LOT-2026-A', NULL, NULL, 'Tunis', NOW() - INTERVAL '2 days'),
(11, 3, 'EN_ATTENTE', 'RAMASSE', 3, 'Karim Jlassi', 'LIVREUR', NULL, NULL, NULL, 'Boutique Nour', NOW() - INTERVAL '1 day'),
(12, 3, 'RAMASSE', 'AU_DEPOT', 2, 'Sonia Trabelsi', 'AGENT', NULL, NULL, NULL, 'Dépôt central', NOW() - INTERVAL '12 hours'),
(13, 4, NULL, 'EN_ATTENTE', 4, 'Nour Bouazizi', 'CLIENT', NULL, NULL, NULL, 'Tunis', NOW() - INTERVAL '2 days'),
(14, 4, 'EN_ATTENTE', 'AU_DEPOT', 2, 'Sonia Trabelsi', 'AGENT', NULL, NULL, NULL, 'Dépôt central', NOW() - INTERVAL '2 days' + INTERVAL '4 hours'),
(15, 4, 'AU_DEPOT', 'EN_COURS_LIVRAISON', 2, 'Sonia Trabelsi', 'AGENT', NULL, NULL, NULL, 'Dépôt central', NOW() - INTERVAL '1 day'),
(16, 4, 'EN_COURS_LIVRAISON', 'REPORTE', 3, 'Karim Jlassi', 'LIVREUR', 'Destinataire absent', NULL, CURRENT_DATE + 2, 'Tunis', NOW() - INTERVAL '6 hours'),
(17, 5, NULL, 'EN_ATTENTE', 4, 'Nour Bouazizi', 'CLIENT', 'Import en masse LOT-2026-A', NULL, NULL, 'Tunis', NOW() - INTERVAL '1 day'),
(18, 6, NULL, 'EN_ATTENTE', 4, 'Nour Bouazizi', 'CLIENT', NULL, NULL, NULL, 'Tunis', NOW() - INTERVAL '3 days'),
(19, 6, 'EN_ATTENTE', 'AU_DEPOT', 2, 'Sonia Trabelsi', 'AGENT', NULL, NULL, NULL, 'Dépôt central', NOW() - INTERVAL '3 days' + INTERVAL '2 hours'),
(20, 6, 'AU_DEPOT', 'EN_COURS_LIVRAISON', 2, 'Sonia Trabelsi', 'AGENT', NULL, NULL, NULL, 'Dépôt central', NOW() - INTERVAL '2 days'),
(21, 6, 'EN_COURS_LIVRAISON', 'INJOIGNABLE', 3, 'Karim Jlassi', 'LIVREUR', 'Tentative 2', 'Téléphone éteint', NULL, 'Tunis', NOW() - INTERVAL '1 day'),
(22, 7, NULL, 'EN_ATTENTE', 4, 'Nour Bouazizi', 'CLIENT', NULL, NULL, NULL, 'Tunis', NOW() - INTERVAL '6 days'),
(23, 7, 'EN_COURS_LIVRAISON', 'LIVRE', 3, 'Karim Jlassi', 'LIVREUR', 'COD encaissé : 95.000 DT', NULL, NULL, 'Tunis', NOW() - INTERVAL '5 days' + INTERVAL '3 hours'),
(24, 7, 'LIVRE', 'PAYE', 1, 'Amine Ben Salem', 'ADMIN', 'Virement effectué', NULL, NULL, 'Agence', NOW() - INTERVAL '1 day'),
(25, 8, NULL, 'EN_ATTENTE', 4, 'Nour Bouazizi', 'CLIENT', NULL, NULL, NULL, 'Tunis', NOW() - INTERVAL '4 days'),
(26, 8, 'AU_DEPOT', 'EN_COURS_LIVRAISON', 2, 'Sonia Trabelsi', 'AGENT', NULL, NULL, NULL, 'Dépôt central', NOW() - INTERVAL '3 days'),
(27, 8, 'EN_COURS_LIVRAISON', 'RETOUR_EN_COURS', 3, 'Karim Jlassi', 'LIVREUR', 'Refus du destinataire', 'Destinataire a refusé le colis', NULL, 'Tunis', NOW() - INTERVAL '1 day'),
(28, 9, NULL, 'EN_ATTENTE', 4, 'Nour Bouazizi', 'CLIENT', 'Import en masse LOT-2026-A', NULL, NULL, 'Tunis', NOW() - INTERVAL '1 day'),
(29, 9, 'EN_ATTENTE', 'RAMASSE', 3, 'Karim Jlassi', 'LIVREUR', NULL, NULL, NULL, 'Boutique Nour', NOW() - INTERVAL '5 hours'),
(30, 10, NULL, 'EN_ATTENTE', 4, 'Nour Bouazizi', 'CLIENT', NULL, NULL, NULL, 'Tunis', NOW() - INTERVAL '5 days'),
(31, 10, 'EN_COURS_LIVRAISON', 'LIVRE', 5, 'Mehdi Kacem', 'LIVREUR', 'COD encaissé : 250.000 DT', NULL, NULL, 'Sfax', NOW() - INTERVAL '4 days' + INTERVAL '6 hours'),
(32, 11, NULL, 'EN_ATTENTE', 4, 'Nour Bouazizi', 'CLIENT', 'Import en masse LOT-2026-B', NULL, NULL, 'Tunis', NOW() - INTERVAL '6 hours'),
(33, 12, NULL, 'EN_ATTENTE', 4, 'Nour Bouazizi', 'CLIENT', NULL, NULL, NULL, 'Tunis', NOW() - INTERVAL '7 days'),
(34, 12, 'AU_DEPOT', 'EN_COURS_LIVRAISON', 2, 'Sonia Trabelsi', 'AGENT', NULL, NULL, NULL, 'Dépôt central', NOW() - INTERVAL '6 days'),
(35, 12, 'EN_COURS_LIVRAISON', 'RETOUR_EN_COURS', 3, 'Karim Jlassi', 'LIVREUR', NULL, 'Adresse erronée', NULL, 'Tunis', NOW() - INTERVAL '5 days'),
(36, 12, 'RETOUR_EN_COURS', 'RETOURNE_EXPEDITEUR', 2, 'Sonia Trabelsi', 'AGENT', 'Restitution à l expéditeur', NULL, NULL, 'Dépôt central', NOW() - INTERVAL '3 days');

INSERT INTO audit_logs (id, actor_id, actor_email, actor_role, action, entity_type, entity_id, details, created_at) VALUES
(1, 1, 'admin@colisflow.tn', 'ADMIN', 'SYSTEM_INIT', 'APPLICATION', 'ColisFlow', 'Initialisation des données de démonstration', NOW() - INTERVAL '7 days'),
(2, 2, 'agent@colisflow.tn', 'AGENT', 'PARCEL_ASSIGNED', 'PARCEL', 'CF-2026-000101', 'Assigné à Karim Jlassi', NOW() - INTERVAL '2 days'),
(3, 3, 'livreur@colisflow.tn', 'LIVREUR', 'PARCEL_DELIVERED', 'PARCEL', 'CF-2026-000101', 'COD 85.000 DT encaissé', NOW() - INTERVAL '2 days'),
(4, 1, 'admin@colisflow.tn', 'ADMIN', 'INVOICE_PAID', 'INVOICE', 'CF-2026-000107', 'Règlement expéditeur enregistré', NOW() - INTERVAL '1 day');

-- Resynchronise les séquences BIGSERIAL après insertion d'identifiants explicites
SELECT setval(pg_get_serial_sequence('users', 'id'), (SELECT MAX(id) FROM users));
SELECT setval(pg_get_serial_sequence('zones', 'id'), (SELECT MAX(id) FROM zones));
SELECT setval(pg_get_serial_sequence('client_custom_pricing', 'id'), (SELECT MAX(id) FROM client_custom_pricing));
SELECT setval(pg_get_serial_sequence('pickup_addresses', 'id'), (SELECT MAX(id) FROM pickup_addresses));
SELECT setval(pg_get_serial_sequence('pickup_requests', 'id'), (SELECT MAX(id) FROM pickup_requests));
SELECT setval(pg_get_serial_sequence('parcels', 'id'), (SELECT MAX(id) FROM parcels));
SELECT setval(pg_get_serial_sequence('parcel_status_history', 'id'), (SELECT MAX(id) FROM parcel_status_history));
SELECT setval(pg_get_serial_sequence('audit_logs', 'id'), (SELECT MAX(id) FROM audit_logs));
SELECT setval(pg_get_serial_sequence('invoices', 'id'), 1, false);
SELECT setval(pg_get_serial_sequence('cash_reconciliations', 'id'), 1, false);
