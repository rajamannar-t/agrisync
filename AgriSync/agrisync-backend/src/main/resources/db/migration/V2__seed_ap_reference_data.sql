-- AgriSync V2 Reference Data: Categories, Agricultural Activities, Activity Mappings,
-- and all 26 Andhra Pradesh Districts with real district HQ coordinates.
-- Additional mandals/villages from official AP revenue datasets can be imported via
-- POST /api/admin/locations/import (CSV/JSON) without fabricating coordinates.

INSERT INTO machinery_categories (name, slug, description, default_hours_per_acre, active) VALUES
('Tractor', 'tractor', 'Multi-purpose farm tractor for hauling and field attachments', 1.20, TRUE),
('Rotavator', 'rotavator', 'Rotary tillage implement for seedbed preparation and soil pulverizing', 1.00, TRUE),
('Cultivator', 'cultivator', 'Tine implement for secondary tillage and weed loosening', 0.90, TRUE),
('Plough', 'plough', 'Primary tillage implement for turning and breaking agricultural soil', 1.40, TRUE),
('Harvester', 'harvester', 'Crop harvesting machine for paddy, maize, and grain fields', 0.80, TRUE),
('Seed Drill', 'seed-drill', 'Row sowing implement for uniform seed placement', 1.00, TRUE),
('Power Tiller', 'power-tiller', 'Compact walk-behind machine suited for small and fragmented plots', 2.00, TRUE),
('Rice Transplanter', 'rice-transplanter', 'Paddy seedling transplanting machine for wet fields', 1.50, TRUE),
('Agricultural Sprayer', 'agricultural-sprayer', 'Crop spraying unit for uniform liquid application', 0.60, TRUE),
('Thresher', 'thresher', 'Post-harvest grain separation machine for paddy and pulses', 1.20, TRUE),
('Tractor Trailer', 'tractor-trailer', 'Agricultural haulage trailer for crop and input transport', 1.00, TRUE),
('Land Leveler', 'land-leveler', 'Blade or bucket leveler for uniform irrigation grading', 1.10, TRUE);

INSERT INTO agricultural_activities (name, slug, description, active) VALUES
('Land Preparation', 'land-preparation', 'Primary and secondary field conditioning before sowing', TRUE),
('Ploughing', 'ploughing', 'Turning and loosening topsoil prior to cropping', TRUE),
('Sowing', 'sowing', 'Direct row or line seeding across prepared plots', TRUE),
('Transplanting', 'transplanting', 'Placing paddy seedlings into puddled fields', TRUE),
('Spraying', 'spraying', 'Liquid crop-care application across standing crops', TRUE),
('Harvesting', 'harvesting', 'Cutting and gathering mature crops from the field', TRUE),
('Threshing', 'threshing', 'Separating grain from harvested stalks and husks', TRUE),
('Transportation', 'transportation', 'Hauling produce, straw, and field inputs by road', TRUE),
('Land Leveling', 'land-leveling', 'Grading uneven plots for efficient water flow', TRUE);

-- Configurable suitability mappings (0.000 - 1.000)
INSERT INTO category_activity_mappings (category_id, activity_id, suitability_score, is_primary)
SELECT c.id, a.id, m.score, m.is_primary
FROM (
    SELECT 'rotavator' AS cslug, 'land-preparation' AS aslug, 1.000 AS score, TRUE AS is_primary
    UNION ALL SELECT 'cultivator', 'land-preparation', 0.900, TRUE
    UNION ALL SELECT 'tractor', 'land-preparation', 0.800, FALSE
    UNION ALL SELECT 'power-tiller', 'land-preparation', 0.850, FALSE
    UNION ALL SELECT 'plough', 'land-preparation', 0.780, FALSE
    UNION ALL SELECT 'plough', 'ploughing', 1.000, TRUE
    UNION ALL SELECT 'cultivator', 'ploughing', 0.860, FALSE
    UNION ALL SELECT 'rotavator', 'ploughing', 0.820, FALSE
    UNION ALL SELECT 'power-tiller', 'ploughing', 0.800, FALSE
    UNION ALL SELECT 'tractor', 'ploughing', 0.750, FALSE
    UNION ALL SELECT 'seed-drill', 'sowing', 1.000, TRUE
    UNION ALL SELECT 'tractor', 'sowing', 0.720, FALSE
    UNION ALL SELECT 'rice-transplanter', 'transplanting', 1.000, TRUE
    UNION ALL SELECT 'power-tiller', 'transplanting', 0.550, FALSE
    UNION ALL SELECT 'agricultural-sprayer', 'spraying', 1.000, TRUE
    UNION ALL SELECT 'harvester', 'harvesting', 1.000, TRUE
    UNION ALL SELECT 'thresher', 'threshing', 1.000, TRUE
    UNION ALL SELECT 'tractor-trailer', 'transportation', 1.000, TRUE
    UNION ALL SELECT 'tractor', 'transportation', 0.850, FALSE
    UNION ALL SELECT 'land-leveler', 'land-leveling', 1.000, TRUE
    UNION ALL SELECT 'tractor', 'land-leveling', 0.700, FALSE
) m
JOIN machinery_categories c ON c.slug = m.cslug
JOIN agricultural_activities a ON a.slug = m.aslug;

-- All 26 Andhra Pradesh Districts with published district headquarters coordinates
INSERT INTO districts (state_name, name, code, latitude, longitude, active) VALUES
('Andhra Pradesh', 'Srikakulam', 'AP-SRK', 18.2949000, 83.8938000, TRUE),
('Andhra Pradesh', 'Parvathipuram Manyam', 'AP-PVM', 18.7781000, 83.4281000, TRUE),
('Andhra Pradesh', 'Vizianagaram', 'AP-VZM', 18.1067000, 83.3956000, TRUE),
('Andhra Pradesh', 'Visakhapatnam', 'AP-VSP', 17.6868000, 83.2185000, TRUE),
('Andhra Pradesh', 'Alluri Sitharama Raju', 'AP-ASR', 18.0816000, 82.6602000, TRUE),
('Andhra Pradesh', 'Anakapalli', 'AP-AKP', 17.6913000, 83.0039000, TRUE),
('Andhra Pradesh', 'Kakinada', 'AP-KKD', 16.9891000, 82.2475000, TRUE),
('Andhra Pradesh', 'Dr. B.R. Ambedkar Konaseema', 'AP-KNS', 16.5787000, 82.0061000, TRUE),
('Andhra Pradesh', 'East Godavari', 'AP-EG', 17.0005000, 81.8040000, TRUE),
('Andhra Pradesh', 'Eluru', 'AP-ELR', 16.7107000, 81.0952000, TRUE),
('Andhra Pradesh', 'West Godavari', 'AP-WG', 16.5449000, 81.5212000, TRUE),
('Andhra Pradesh', 'NTR', 'AP-NTR', 16.5062000, 80.6480000, TRUE),
('Andhra Pradesh', 'Krishna', 'AP-KRS', 16.1875000, 81.1389000, TRUE),
('Andhra Pradesh', 'Palnadu', 'AP-PLN', 16.2359000, 80.0490000, TRUE),
('Andhra Pradesh', 'Guntur', 'AP-GNT', 16.3067000, 80.4365000, TRUE),
('Andhra Pradesh', 'Bapatla', 'AP-BPT', 15.9044000, 80.4675000, TRUE),
('Andhra Pradesh', 'Prakasam', 'AP-PRK', 15.5057000, 80.0499000, TRUE),
('Andhra Pradesh', 'Sri Potti Sriramulu Nellore', 'AP-NLR', 14.4426000, 79.9865000, TRUE),
('Andhra Pradesh', 'Kurnool', 'AP-KNL', 15.8281000, 78.0373000, TRUE),
('Andhra Pradesh', 'Nandyal', 'AP-NDL', 15.4777000, 78.4836000, TRUE),
('Andhra Pradesh', 'Ananthapuramu', 'AP-ATP', 14.6819000, 77.6006000, TRUE),
('Andhra Pradesh', 'Sri Sathya Sai', 'AP-SSS', 14.1652000, 77.8117000, TRUE),
('Andhra Pradesh', 'YSR', 'AP-YSR', 14.4673000, 78.8242000, TRUE),
('Andhra Pradesh', 'Annamayya', 'AP-ANM', 14.0596000, 78.7517000, TRUE),
('Andhra Pradesh', 'Tirupati', 'AP-TPT', 13.6288000, 79.4192000, TRUE),
('Andhra Pradesh', 'Chittoor', 'AP-CTR', 13.2172000, 79.1003000, TRUE);

-- Verified real mandals across major agricultural clusters in AP
INSERT INTO mandals (district_id, name, code, latitude, longitude)
SELECT d.id, m.name, m.code, m.lat, m.lng
FROM (
    SELECT 'AP-GNT' AS dcode, 'Tenali' AS name, 'GNT-TNL' AS code, 16.2428000 AS lat, 80.6400000 AS lng
    UNION ALL SELECT 'AP-GNT', 'Mangalagiri', 'GNT-MGL', 16.4307000, 80.5681000
    UNION ALL SELECT 'AP-GNT', 'Guntur Rural', 'GNT-GNR', 16.3067000, 80.4365000
    UNION ALL SELECT 'AP-GNT', 'Ponnur', 'GNT-PNR', 16.0680000, 80.5535000
    UNION ALL SELECT 'AP-PLN', 'Narasaraopet', 'PLN-NRP', 16.2359000, 80.0490000
    UNION ALL SELECT 'AP-PLN', 'Sattenapalle', 'PLN-STP', 16.3962000, 80.1510000
    UNION ALL SELECT 'AP-BPT', 'Bapatla', 'BPT-BPT', 15.9044000, 80.4675000
    UNION ALL SELECT 'AP-BPT', 'Chirala', 'BPT-CRL', 15.8238000, 80.3522000
    UNION ALL SELECT 'AP-NTR', 'Vijayawada Rural', 'NTR-VJR', 16.5062000, 80.6480000
    UNION ALL SELECT 'AP-NTR', 'Nandigama', 'NTR-NDG', 16.7745000, 80.2891000
    UNION ALL SELECT 'AP-KRS', 'Machilipatnam', 'KRS-MTM', 16.1875000, 81.1389000
    UNION ALL SELECT 'AP-KRS', 'Gudivada', 'KRS-GDV', 16.4352000, 80.9956000
    UNION ALL SELECT 'AP-ELR', 'Eluru', 'ELR-ELR', 16.7107000, 81.0952000
    UNION ALL SELECT 'AP-WG', 'Bhimavaram', 'WG-BVM', 16.5449000, 81.5212000
    UNION ALL SELECT 'AP-WG', 'Tadepalligudem', 'WG-TPG', 16.8147000, 81.5270000
    UNION ALL SELECT 'AP-EG', 'Rajahmundry Rural', 'EG-RJY', 17.0005000, 81.8040000
    UNION ALL SELECT 'AP-KKD', 'Kakinada Rural', 'KKD-KKR', 16.9891000, 82.2475000
    UNION ALL SELECT 'AP-KNS', 'Amalapuram', 'KNS-AML', 16.5787000, 82.0061000
    UNION ALL SELECT 'AP-PRK', 'Ongole', 'PRK-OGL', 15.5057000, 80.0499000
    UNION ALL SELECT 'AP-NLR', 'Nellore Rural', 'NLR-NLR', 14.4426000, 79.9865000
    UNION ALL SELECT 'AP-KNL', 'Kurnool', 'KNL-KNL', 15.8281000, 78.0373000
    UNION ALL SELECT 'AP-NDL', 'Nandyal', 'NDL-NDL', 15.4777000, 78.4836000
    UNION ALL SELECT 'AP-ATP', 'Anantapur', 'ATP-ATP', 14.6819000, 77.6006000
    UNION ALL SELECT 'AP-SSS', 'Hindupur', 'SSS-HDP', 13.8281000, 77.4914000
    UNION ALL SELECT 'AP-YSR', 'Proddatur', 'YSR-PDT', 14.7502000, 78.5481000
    UNION ALL SELECT 'AP-TPT', 'Tirupati Rural', 'TPT-TPR', 13.6288000, 79.4192000
    UNION ALL SELECT 'AP-CTR', 'Chittoor', 'CTR-CTR', 13.2172000, 79.1003000
    UNION ALL SELECT 'AP-AKP', 'Anakapalli', 'AKP-AKP', 17.6913000, 83.0039000
    UNION ALL SELECT 'AP-VZM', 'Vizianagaram', 'VZM-VZM', 18.1067000, 83.3956000
    UNION ALL SELECT 'AP-SRK', 'Srikakulam', 'SRK-SRK', 18.2949000, 83.8938000
) m
JOIN districts d ON d.code = m.dcode;

-- Verified real villages / headquarters towns across those mandals
INSERT INTO villages (mandal_id, name, pincode, latitude, longitude)
SELECT md.id, v.name, v.pin, v.lat, v.lng
FROM (
    SELECT 'GNT-TNL' AS mcode, 'Tenali' AS name, '522201' AS pin, 16.2428000 AS lat, 80.6400000 AS lng
    UNION ALL SELECT 'GNT-TNL', 'Angalakuduru', '522211', 16.2655000, 80.6194000
    UNION ALL SELECT 'GNT-TNL', 'Sangam Jagarlamudi', '522213', 16.2564000, 80.5628000
    UNION ALL SELECT 'GNT-MGL', 'Mangalagiri', '522503', 16.4307000, 80.5681000
    UNION ALL SELECT 'GNT-MGL', 'Atmakur', '522503', 16.4281000, 80.5422000
    UNION ALL SELECT 'GNT-GNR', 'Guntur', '522001', 16.3067000, 80.4365000
    UNION ALL SELECT 'GNT-GNR', 'Nallapadu', '522005', 16.3025000, 80.3822000
    UNION ALL SELECT 'GNT-PNR', 'Ponnur', '522124', 16.0680000, 80.5535000
    UNION ALL SELECT 'PLN-NRP', 'Narasaraopet', '522601', 16.2359000, 80.0490000
    UNION ALL SELECT 'PLN-STP', 'Sattenapalle', '522403', 16.3962000, 80.1510000
    UNION ALL SELECT 'BPT-BPT', 'Bapatla', '522101', 15.9044000, 80.4675000
    UNION ALL SELECT 'BPT-CRL', 'Chirala', '523155', 15.8238000, 80.3522000
    UNION ALL SELECT 'NTR-VJR', 'Gannavaram', '521101', 16.5391000, 80.8051000
    UNION ALL SELECT 'NTR-VJR', 'Kankipadu', '521151', 16.4472000, 80.7617000
    UNION ALL SELECT 'NTR-NDG', 'Nandigama', '521185', 16.7745000, 80.2891000
    UNION ALL SELECT 'KRS-MTM', 'Machilipatnam', '521001', 16.1875000, 81.1389000
    UNION ALL SELECT 'KRS-GDV', 'Gudivada', '521301', 16.4352000, 80.9956000
    UNION ALL SELECT 'ELR-ELR', 'Eluru', '534001', 16.7107000, 81.0952000
    UNION ALL SELECT 'WG-BVM', 'Bhimavaram', '534201', 16.5449000, 81.5212000
    UNION ALL SELECT 'WG-TPG', 'Tadepalligudem', '534101', 16.8147000, 81.5270000
    UNION ALL SELECT 'EG-RJY', 'Rajahmundry', '533101', 17.0005000, 81.8040000
    UNION ALL SELECT 'KKD-KKR', 'Kakinada', '533001', 16.9891000, 82.2475000
    UNION ALL SELECT 'KNS-AML', 'Amalapuram', '533201', 16.5787000, 82.0061000
    UNION ALL SELECT 'PRK-OGL', 'Ongole', '523001', 15.5057000, 80.0499000
    UNION ALL SELECT 'NLR-NLR', 'Nellore', '524001', 14.4426000, 79.9865000
    UNION ALL SELECT 'KNL-KNL', 'Kurnool', '518001', 15.8281000, 78.0373000
    UNION ALL SELECT 'NDL-NDL', 'Nandyal', '518501', 15.4777000, 78.4836000
    UNION ALL SELECT 'ATP-ATP', 'Anantapur', '515001', 14.6819000, 77.6006000
    UNION ALL SELECT 'SSS-HDP', 'Hindupur', '515201', 13.8281000, 77.4914000
    UNION ALL SELECT 'YSR-PDT', 'Proddatur', '516360', 14.7502000, 78.5481000
    UNION ALL SELECT 'TPT-TPR', 'Tirupati', '517501', 13.6288000, 79.4192000
    UNION ALL SELECT 'CTR-CTR', 'Chittoor', '517001', 13.2172000, 79.1003000
    UNION ALL SELECT 'AKP-AKP', 'Anakapalli', '531001', 17.6913000, 83.0039000
    UNION ALL SELECT 'VZM-VZM', 'Vizianagaram', '535001', 18.1067000, 83.3956000
    UNION ALL SELECT 'SRK-SRK', 'Srikakulam', '532001', 18.2949000, 83.8938000
) v
JOIN mandals md ON md.code = v.mcode;
