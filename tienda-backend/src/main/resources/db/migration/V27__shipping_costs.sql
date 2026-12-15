-- Envíos: zonas de precio (con IVA incluido) y ciudades de destino, tomadas del cotizador nacional
-- de Servientrega con origen Machala (diciembre 2026). Los precios se pueden cambiar desde el panel.
CREATE TABLE shipping_zones (
    code           VARCHAR(20)   PRIMARY KEY,
    name           VARCHAR(80)   NOT NULL,
    base_price     NUMERIC(10,2) NOT NULL CHECK (base_price >= 0),
    extra_kg_price NUMERIC(10,2) NOT NULL CHECK (extra_kg_price >= 0),
    sort_order     INT           NOT NULL
);

CREATE TABLE shipping_destinations (
    province  VARCHAR(60) NOT NULL,
    city      VARCHAR(80) NOT NULL,
    zone_code VARCHAR(20) NOT NULL REFERENCES shipping_zones (code),
    PRIMARY KEY (province, city)
);
CREATE INDEX idx_shipping_destinations_zone ON shipping_destinations (zone_code);

INSERT INTO shipping_zones (code, name, base_price, extra_kg_price, sort_order) VALUES
    ('LOCAL', 'Local (Machala y alrededores)', 2.67, 0.46, 1),
    ('CERCANA', 'Cercana (ciudades grandes del Sur y Costa)', 5.50, 0.71, 2),
    ('REGIONAL', 'Regional (Quito, Sierra centro y norte)', 6.16, 0.95, 3),
    ('NACIONAL', 'Nacional (resto del país)', 7.29, 1.18, 4),
    ('GALAPAGOS', 'Galápagos', 13.33, 4.36, 5);

INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('El Oro', 'El Cambio', 'LOCAL'),
    ('El Oro', 'Machala', 'LOCAL'),
    ('El Oro', 'Puerto Bolívar', 'LOCAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Azuay', 'Cuenca', 'CERCANA'),
    ('Azuay', 'Gualaceo', 'CERCANA');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Cañar', 'Azogues', 'CERCANA'),
    ('Cañar', 'Cañar', 'CERCANA'),
    ('Cañar', 'Javier Loyola', 'CERCANA');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Chimborazo', 'Cumanda', 'CERCANA');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('El Oro', 'Arenillas', 'CERCANA'),
    ('El Oro', 'Buena Vista', 'CERCANA'),
    ('El Oro', 'El Guabo', 'CERCANA'),
    ('El Oro', 'Huaquillas', 'CERCANA'),
    ('El Oro', 'La Avanzada', 'CERCANA'),
    ('El Oro', 'La Peana', 'CERCANA'),
    ('El Oro', 'Loma de Franco', 'CERCANA'),
    ('El Oro', 'Pasaje', 'CERCANA'),
    ('El Oro', 'Piñas', 'CERCANA'),
    ('El Oro', 'Portovelo', 'CERCANA'),
    ('El Oro', 'Puerto Hualtaco', 'CERCANA'),
    ('El Oro', 'Zaruma', 'CERCANA');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Guayas', 'Boca de Cana', 'CERCANA'),
    ('Guayas', 'Bucay', 'CERCANA'),
    ('Guayas', 'Chiveria', 'CERCANA'),
    ('Guayas', 'Chongon', 'CERCANA'),
    ('Guayas', 'Coloradal', 'CERCANA'),
    ('Guayas', 'Duran', 'CERCANA'),
    ('Guayas', 'El Empalme', 'CERCANA'),
    ('Guayas', 'El Triunfo', 'CERCANA'),
    ('Guayas', 'General Antonio Elizalde', 'CERCANA'),
    ('Guayas', 'Guayaquil', 'CERCANA'),
    ('Guayas', 'Ingenio San Carlos', 'CERCANA'),
    ('Guayas', 'La Maravilla', 'CERCANA'),
    ('Guayas', 'La Puntilla', 'CERCANA'),
    ('Guayas', 'La T de Salitre', 'CERCANA'),
    ('Guayas', 'La Toma', 'CERCANA'),
    ('Guayas', 'Las Animas', 'CERCANA'),
    ('Guayas', 'Milagro', 'CERCANA'),
    ('Guayas', 'Naranjal', 'CERCANA'),
    ('Guayas', 'Puente Lucia', 'CERCANA');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Loja', 'Loja', 'CERCANA');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Los Ríos', 'Babahoyo', 'CERCANA'),
    ('Los Ríos', 'Quevedo', 'CERCANA'),
    ('Los Ríos', 'Ventanas', 'CERCANA');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Manabí', 'Bahía de Caráquez', 'CERCANA'),
    ('Manabí', 'Chone', 'CERCANA'),
    ('Manabí', 'El Carmen', 'CERCANA'),
    ('Manabí', 'Jipijapa', 'CERCANA'),
    ('Manabí', 'Manta', 'CERCANA'),
    ('Manabí', 'Montecristi', 'CERCANA'),
    ('Manabí', 'Portoviejo', 'CERCANA');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Santa Elena', 'La Libertad', 'CERCANA'),
    ('Santa Elena', 'Muey', 'CERCANA');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Azuay', 'Baños', 'REGIONAL'),
    ('Azuay', 'Guachapala', 'REGIONAL'),
    ('Azuay', 'Ricaurte', 'REGIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Bolívar', '1ero de Mayo', 'REGIONAL'),
    ('Bolívar', '4 Esquinas', 'REGIONAL'),
    ('Bolívar', 'Balzapamba', 'REGIONAL'),
    ('Bolívar', 'Guaranda', 'REGIONAL'),
    ('Bolívar', 'Pisagua Alto', 'REGIONAL'),
    ('Bolívar', 'San Jose de Chimbo', 'REGIONAL'),
    ('Bolívar', 'San Pablo de Atenas', 'REGIONAL'),
    ('Bolívar', 'San Simón', 'REGIONAL'),
    ('Bolívar', 'Vinchoa', 'REGIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Carchi', 'San Gabriel', 'REGIONAL'),
    ('Carchi', 'Tulcan', 'REGIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Cañar', 'Guapán', 'REGIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Chimborazo', 'Alausi', 'REGIONAL'),
    ('Chimborazo', 'Chunchi', 'REGIONAL'),
    ('Chimborazo', 'Licán', 'REGIONAL'),
    ('Chimborazo', 'Pallatanga', 'REGIONAL'),
    ('Chimborazo', 'Riobamba', 'REGIONAL'),
    ('Chimborazo', 'San Andrés', 'REGIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Cotopaxi', 'Anchilivi', 'REGIONAL'),
    ('Cotopaxi', 'Belisario Quevedo', 'REGIONAL'),
    ('Cotopaxi', 'Chipualo', 'REGIONAL'),
    ('Cotopaxi', 'El Corazón', 'REGIONAL'),
    ('Cotopaxi', 'La Victoria', 'REGIONAL'),
    ('Cotopaxi', 'Latacunga', 'REGIONAL'),
    ('Cotopaxi', 'Moraspungo', 'REGIONAL'),
    ('Cotopaxi', 'Mulalillo', 'REGIONAL'),
    ('Cotopaxi', 'Pangua', 'REGIONAL'),
    ('Cotopaxi', 'Panzaleo', 'REGIONAL'),
    ('Cotopaxi', 'Patain', 'REGIONAL'),
    ('Cotopaxi', 'Poalo', 'REGIONAL'),
    ('Cotopaxi', 'Rumipamba', 'REGIONAL'),
    ('Cotopaxi', 'Salcedo', 'REGIONAL'),
    ('Cotopaxi', 'San Marcos', 'REGIONAL'),
    ('Cotopaxi', 'Tanicuchi', 'REGIONAL'),
    ('Cotopaxi', 'Yanayacu', 'REGIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('El Oro', 'Balsas', 'REGIONAL'),
    ('El Oro', 'Caña Quemada', 'REGIONAL'),
    ('El Oro', 'El Porton', 'REGIONAL'),
    ('El Oro', 'La Iberia', 'REGIONAL'),
    ('El Oro', 'Rio Bonito', 'REGIONAL'),
    ('El Oro', 'San Vicente del Jobo', 'REGIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Esmeraldas', 'Esmeraldas', 'REGIONAL'),
    ('Esmeraldas', 'La Concordia', 'REGIONAL'),
    ('Esmeraldas', 'La Y de Calderón', 'REGIONAL'),
    ('Esmeraldas', 'Las Peñas', 'REGIONAL'),
    ('Esmeraldas', 'Quinindé', 'REGIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Guayas', 'Virgen de Fatima Km 26', 'REGIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Imbabura', 'Atuntaqui', 'REGIONAL'),
    ('Imbabura', 'Ibarra', 'REGIONAL'),
    ('Imbabura', 'Otavalo', 'REGIONAL'),
    ('Imbabura', 'Pinsaqui', 'REGIONAL'),
    ('Imbabura', 'San José', 'REGIONAL'),
    ('Imbabura', 'Santo Domingo Imbabura', 'REGIONAL'),
    ('Imbabura', 'Yachay', 'REGIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Los Ríos', 'Entrada de San Juan', 'REGIONAL'),
    ('Los Ríos', 'Fumisa', 'REGIONAL'),
    ('Los Ríos', 'La Esperanza', 'REGIONAL'),
    ('Los Ríos', 'La Julia', 'REGIONAL'),
    ('Los Ríos', 'Palmisa', 'REGIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Manabí', 'Ciudad Alfaro', 'REGIONAL'),
    ('Manabí', 'Coaque', 'REGIONAL'),
    ('Manabí', 'Cojimies', 'REGIONAL'),
    ('Manabí', 'Colorado', 'REGIONAL'),
    ('Manabí', 'La Chorrera', 'REGIONAL'),
    ('Manabí', 'Sosote', 'REGIONAL'),
    ('Manabí', 'Sucre (Bahía)', 'REGIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Napo', 'Puerto Napo', 'REGIONAL'),
    ('Napo', 'Tazayacu', 'REGIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Pichincha', 'Alangasi', 'REGIONAL'),
    ('Pichincha', 'Aloag', 'REGIONAL'),
    ('Pichincha', 'Aloasi', 'REGIONAL'),
    ('Pichincha', 'Amaguana', 'REGIONAL'),
    ('Pichincha', 'Ayora', 'REGIONAL'),
    ('Pichincha', 'Calacali', 'REGIONAL'),
    ('Pichincha', 'Calderón', 'REGIONAL'),
    ('Pichincha', 'Cayambe', 'REGIONAL'),
    ('Pichincha', 'Conocoto', 'REGIONAL'),
    ('Pichincha', 'Cumbayá', 'REGIONAL'),
    ('Pichincha', 'La Armenia', 'REGIONAL'),
    ('Pichincha', 'Llano Chico', 'REGIONAL'),
    ('Pichincha', 'Llano Grande', 'REGIONAL'),
    ('Pichincha', 'Mejía', 'REGIONAL'),
    ('Pichincha', 'Miravalle', 'REGIONAL'),
    ('Pichincha', 'Monjas', 'REGIONAL'),
    ('Pichincha', 'Pifo', 'REGIONAL'),
    ('Pichincha', 'Pintag', 'REGIONAL'),
    ('Pichincha', 'Pomasqui', 'REGIONAL'),
    ('Pichincha', 'Puembo', 'REGIONAL'),
    ('Pichincha', 'Pusuqui', 'REGIONAL'),
    ('Pichincha', 'Quito', 'REGIONAL'),
    ('Pichincha', 'San Antonio de Pichincha', 'REGIONAL'),
    ('Pichincha', 'San Jose de Moran', 'REGIONAL'),
    ('Pichincha', 'San Juan de Calderón', 'REGIONAL'),
    ('Pichincha', 'San Rafael', 'REGIONAL'),
    ('Pichincha', 'Sangolquí', 'REGIONAL'),
    ('Pichincha', 'Tababela', 'REGIONAL'),
    ('Pichincha', 'Uyumbicho', 'REGIONAL'),
    ('Pichincha', 'Zambisa', 'REGIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Santo Domingo de los Tsáchilas', 'Km 14 Quevedo', 'REGIONAL'),
    ('Santo Domingo de los Tsáchilas', 'Km 24 Quevedo', 'REGIONAL'),
    ('Santo Domingo de los Tsáchilas', 'Km 41 via Quevedo', 'REGIONAL'),
    ('Santo Domingo de los Tsáchilas', 'Luz de America', 'REGIONAL'),
    ('Santo Domingo de los Tsáchilas', 'Nuevo Israel', 'REGIONAL'),
    ('Santo Domingo de los Tsáchilas', 'Santo Domingo', 'REGIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Sucumbíos', 'Jivino Verde', 'REGIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Tungurahua', 'Ambato', 'REGIONAL'),
    ('Tungurahua', 'Baños', 'REGIONAL'),
    ('Tungurahua', 'Huambalo', 'REGIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Azuay', 'Chordeleg', 'NACIONAL'),
    ('Azuay', 'Cumbe', 'NACIONAL'),
    ('Azuay', 'El Pan', 'NACIONAL'),
    ('Azuay', 'Girón', 'NACIONAL'),
    ('Azuay', 'Nabón', 'NACIONAL'),
    ('Azuay', 'Oña', 'NACIONAL'),
    ('Azuay', 'Paute', 'NACIONAL'),
    ('Azuay', 'Ponce Enriquez', 'NACIONAL'),
    ('Azuay', 'Pucara', 'NACIONAL'),
    ('Azuay', 'San Fernando', 'NACIONAL'),
    ('Azuay', 'Santa Isabel', 'NACIONAL'),
    ('Azuay', 'Sayuasi', 'NACIONAL'),
    ('Azuay', 'Sevilla de Oro', 'NACIONAL'),
    ('Azuay', 'Sigsig', 'NACIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Bolívar', 'Asuncion', 'NACIONAL'),
    ('Bolívar', 'Caluma', 'NACIONAL'),
    ('Bolívar', 'Chillanes', 'NACIONAL'),
    ('Bolívar', 'Chimbo', 'NACIONAL'),
    ('Bolívar', 'Echeandia', 'NACIONAL'),
    ('Bolívar', 'La Magdalena', 'NACIONAL'),
    ('Bolívar', 'Las Naves', 'NACIONAL'),
    ('Bolívar', 'Pisagua Bajo', 'NACIONAL'),
    ('Bolívar', 'San Lorenzo', 'NACIONAL'),
    ('Bolívar', 'San Miguel de Bolívar', 'NACIONAL'),
    ('Bolívar', 'San Pedro de Guanujo', 'NACIONAL'),
    ('Bolívar', 'Santa Fe', 'NACIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Carchi', 'Bolívar', 'NACIONAL'),
    ('Carchi', 'Chitan de Navarretes', 'NACIONAL'),
    ('Carchi', 'Cristobal Colon', 'NACIONAL'),
    ('Carchi', 'Cuesaca', 'NACIONAL'),
    ('Carchi', 'El Ángel', 'NACIONAL'),
    ('Carchi', 'Garcia Moreno', 'NACIONAL'),
    ('Carchi', 'Huaca', 'NACIONAL'),
    ('Carchi', 'Julio Andrade', 'NACIONAL'),
    ('Carchi', 'La Paz', 'NACIONAL'),
    ('Carchi', 'Mira', 'NACIONAL'),
    ('Carchi', 'Pioter', 'NACIONAL'),
    ('Carchi', 'Sandial', 'NACIONAL'),
    ('Carchi', 'Santa Martha de Cuba', 'NACIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Cañar', 'Biblián', 'NACIONAL'),
    ('Cañar', 'Cochancay', 'NACIONAL'),
    ('Cañar', 'Cojitambo', 'NACIONAL'),
    ('Cañar', 'Deleg', 'NACIONAL'),
    ('Cañar', 'Ducur', 'NACIONAL'),
    ('Cañar', 'Ingapirca', 'NACIONAL'),
    ('Cañar', 'La Puntilla', 'NACIONAL'),
    ('Cañar', 'La Troncal', 'NACIONAL'),
    ('Cañar', 'Suscal', 'NACIONAL'),
    ('Cañar', 'Tambo', 'NACIONAL'),
    ('Cañar', 'Voluntad de Dios', 'NACIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Chimborazo', 'Cajabamba', 'NACIONAL'),
    ('Chimborazo', 'Chambo', 'NACIONAL'),
    ('Chimborazo', 'Colta', 'NACIONAL'),
    ('Chimborazo', 'El Guano', 'NACIONAL'),
    ('Chimborazo', 'Guamote', 'NACIONAL'),
    ('Chimborazo', 'Penipe', 'NACIONAL'),
    ('Chimborazo', 'Yaruquies', 'NACIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Cotopaxi', 'Guaytacama', 'NACIONAL'),
    ('Cotopaxi', 'La Maná', 'NACIONAL'),
    ('Cotopaxi', 'Lasso', 'NACIONAL'),
    ('Cotopaxi', 'Mulalao', 'NACIONAL'),
    ('Cotopaxi', 'Pastocalle', 'NACIONAL'),
    ('Cotopaxi', 'Pujilí', 'NACIONAL'),
    ('Cotopaxi', 'Saquisilí', 'NACIONAL'),
    ('Cotopaxi', 'Sigchos', 'NACIONAL'),
    ('Cotopaxi', 'Toacaso', 'NACIONAL'),
    ('Cotopaxi', 'Zumbahua', 'NACIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('El Oro', 'Bajo Alto', 'NACIONAL'),
    ('El Oro', 'Barbones', 'NACIONAL'),
    ('El Oro', 'Bellamaria', 'NACIONAL'),
    ('El Oro', 'El Pache', 'NACIONAL'),
    ('El Oro', 'La Victoria', 'NACIONAL'),
    ('El Oro', 'Marcabelí', 'NACIONAL'),
    ('El Oro', 'Paccha', 'NACIONAL'),
    ('El Oro', 'Puerto Jelí', 'NACIONAL'),
    ('El Oro', 'Shumiral', 'NACIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Esmeraldas', 'Atacames', 'NACIONAL'),
    ('Esmeraldas', 'Borbón', 'NACIONAL'),
    ('Esmeraldas', 'La Independencia', 'NACIONAL'),
    ('Esmeraldas', 'Lagarto', 'NACIONAL'),
    ('Esmeraldas', 'Muisne', 'NACIONAL'),
    ('Esmeraldas', 'Río Verde', 'NACIONAL'),
    ('Esmeraldas', 'Same', 'NACIONAL'),
    ('Esmeraldas', 'San Lorenzo', 'NACIONAL'),
    ('Esmeraldas', 'Súa', 'NACIONAL'),
    ('Esmeraldas', 'Tachina', 'NACIONAL'),
    ('Esmeraldas', 'Tonchigue', 'NACIONAL'),
    ('Esmeraldas', 'Tonsupa', 'NACIONAL'),
    ('Esmeraldas', 'Viche', 'NACIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Guayas', '3 Postes', 'NACIONAL'),
    ('Guayas', 'Alfredo Baquerizo Moreno', 'NACIONAL'),
    ('Guayas', 'Balzar', 'NACIONAL'),
    ('Guayas', 'Boliche', 'NACIONAL'),
    ('Guayas', 'Cerecita', 'NACIONAL'),
    ('Guayas', 'Churute', 'NACIONAL'),
    ('Guayas', 'Colimes', 'NACIONAL'),
    ('Guayas', 'Data de Playas', 'NACIONAL'),
    ('Guayas', 'Daule', 'NACIONAL'),
    ('Guayas', 'El Deseo', 'NACIONAL'),
    ('Guayas', 'El Morro', 'NACIONAL'),
    ('Guayas', 'Engabao', 'NACIONAL'),
    ('Guayas', 'General Vernaza', 'NACIONAL'),
    ('Guayas', 'Isidro Ayora', 'NACIONAL'),
    ('Guayas', 'Jesús María', 'NACIONAL'),
    ('Guayas', 'Jujan', 'NACIONAL'),
    ('Guayas', 'Junquillal', 'NACIONAL'),
    ('Guayas', 'La Victoria', 'NACIONAL'),
    ('Guayas', 'Laurel', 'NACIONAL'),
    ('Guayas', 'Lomas de Sargentillo', 'NACIONAL'),
    ('Guayas', 'Lorenzo de Garaicoa', 'NACIONAL'),
    ('Guayas', 'Manuel J Calle', 'NACIONAL'),
    ('Guayas', 'Marcelino Maridueña', 'NACIONAL'),
    ('Guayas', 'Mariscal Sucre', 'NACIONAL'),
    ('Guayas', 'Matilde Esther', 'NACIONAL'),
    ('Guayas', 'Naranjito', 'NACIONAL'),
    ('Guayas', 'Nobol', 'NACIONAL'),
    ('Guayas', 'Palestina', 'NACIONAL'),
    ('Guayas', 'Pedro Carbo', 'NACIONAL'),
    ('Guayas', 'Petrillo', 'NACIONAL'),
    ('Guayas', 'Playas', 'NACIONAL'),
    ('Guayas', 'Posorja', 'NACIONAL'),
    ('Guayas', 'Progreso', 'NACIONAL'),
    ('Guayas', 'Puerto Inca', 'NACIONAL'),
    ('Guayas', 'Puerto del Engabao', 'NACIONAL'),
    ('Guayas', 'Roberto Astudillo', 'NACIONAL'),
    ('Guayas', 'Salitre', 'NACIONAL'),
    ('Guayas', 'Samborondon', 'NACIONAL'),
    ('Guayas', 'Santa Lucía', 'NACIONAL'),
    ('Guayas', 'Simón Bolívar', 'NACIONAL'),
    ('Guayas', 'Tarifa', 'NACIONAL'),
    ('Guayas', 'Taura', 'NACIONAL'),
    ('Guayas', 'Tenguel', 'NACIONAL'),
    ('Guayas', 'Villa Nueva', 'NACIONAL'),
    ('Guayas', 'Yaguachi', 'NACIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Imbabura', 'Aduana', 'NACIONAL'),
    ('Imbabura', 'Alpachaca', 'NACIONAL'),
    ('Imbabura', 'Andrade Marin', 'NACIONAL'),
    ('Imbabura', 'Caranqui', 'NACIONAL'),
    ('Imbabura', 'Chaltura', 'NACIONAL'),
    ('Imbabura', 'Chorlavi', 'NACIONAL'),
    ('Imbabura', 'Cotacachi', 'NACIONAL'),
    ('Imbabura', 'El Olivo', 'NACIONAL'),
    ('Imbabura', 'El Retorno', 'NACIONAL'),
    ('Imbabura', 'Natabuela', 'NACIONAL'),
    ('Imbabura', 'Pimampiro', 'NACIONAL'),
    ('Imbabura', 'Puerto Lago', 'NACIONAL'),
    ('Imbabura', 'Quiroga', 'NACIONAL'),
    ('Imbabura', 'San Antonio de Ibarra', 'NACIONAL'),
    ('Imbabura', 'San Pablo del Lago', 'NACIONAL'),
    ('Imbabura', 'San Roque', 'NACIONAL'),
    ('Imbabura', 'Urcuquí', 'NACIONAL'),
    ('Imbabura', 'Yaguarcocha', 'NACIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Loja', 'Alamor', 'NACIONAL'),
    ('Loja', 'Algarrobillo', 'NACIONAL'),
    ('Loja', 'Amaluza', 'NACIONAL'),
    ('Loja', 'Cariamanga', 'NACIONAL'),
    ('Loja', 'Catacocha', 'NACIONAL'),
    ('Loja', 'Catamayo', 'NACIONAL'),
    ('Loja', 'Celica', 'NACIONAL'),
    ('Loja', 'Chaguarpamba', 'NACIONAL'),
    ('Loja', 'Cruzpamba', 'NACIONAL'),
    ('Loja', 'El Empalme', 'NACIONAL'),
    ('Loja', 'El Ingenio', 'NACIONAL'),
    ('Loja', 'El Lucero', 'NACIONAL'),
    ('Loja', 'Gonzanamá', 'NACIONAL'),
    ('Loja', 'La Ceiba', 'NACIONAL'),
    ('Loja', 'Macará', 'NACIONAL'),
    ('Loja', 'Malacatos', 'NACIONAL'),
    ('Loja', 'Paltas', 'NACIONAL'),
    ('Loja', 'Pindal', 'NACIONAL'),
    ('Loja', 'Pozul', 'NACIONAL'),
    ('Loja', 'Quilanga', 'NACIONAL'),
    ('Loja', 'Rio Playas', 'NACIONAL'),
    ('Loja', 'Roblones', 'NACIONAL'),
    ('Loja', 'Sabanilla', 'NACIONAL'),
    ('Loja', 'San Lucas', 'NACIONAL'),
    ('Loja', 'Santiago', 'NACIONAL'),
    ('Loja', 'Saraguro', 'NACIONAL'),
    ('Loja', 'Sozoranga', 'NACIONAL'),
    ('Loja', 'Vilcabamba', 'NACIONAL'),
    ('Loja', 'Zapotillo', 'NACIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Los Ríos', 'Baba', 'NACIONAL'),
    ('Los Ríos', 'Buena Fe', 'NACIONAL'),
    ('Los Ríos', 'Caracol', 'NACIONAL'),
    ('Los Ríos', 'Catarama', 'NACIONAL'),
    ('Los Ríos', 'Febres Cordero', 'NACIONAL'),
    ('Los Ríos', 'Guare de Baba', 'NACIONAL'),
    ('Los Ríos', 'Isla de Bejucal', 'NACIONAL'),
    ('Los Ríos', 'La 14 via el Paraiso', 'NACIONAL'),
    ('Los Ríos', 'La Esmeralda', 'NACIONAL'),
    ('Los Ríos', 'Mata de Cacao', 'NACIONAL'),
    ('Los Ríos', 'Mocache', 'NACIONAL'),
    ('Los Ríos', 'Montalvo', 'NACIONAL'),
    ('Los Ríos', 'Palenque', 'NACIONAL'),
    ('Los Ríos', 'Patricia Pilar', 'NACIONAL'),
    ('Los Ríos', 'Pimocha', 'NACIONAL'),
    ('Los Ríos', 'Pueblo Viejo', 'NACIONAL'),
    ('Los Ríos', 'Quinsaloma', 'NACIONAL'),
    ('Los Ríos', 'Ricaurte', 'NACIONAL'),
    ('Los Ríos', 'San Camilo', 'NACIONAL'),
    ('Los Ríos', 'San Jose del Tambo', 'NACIONAL'),
    ('Los Ríos', 'San Juan', 'NACIONAL'),
    ('Los Ríos', 'Urdaneta', 'NACIONAL'),
    ('Los Ríos', 'Valencia', 'NACIONAL'),
    ('Los Ríos', 'Vinces', 'NACIONAL'),
    ('Los Ríos', 'Zulema', 'NACIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Manabí', '10 de Agosto', 'NACIONAL'),
    ('Manabí', '24 de Mayo', 'NACIONAL'),
    ('Manabí', 'Alhajuela', 'NACIONAL'),
    ('Manabí', 'Arenales', 'NACIONAL'),
    ('Manabí', 'Atahualpa (Manabí)', 'NACIONAL'),
    ('Manabí', 'Ayacucho', 'NACIONAL'),
    ('Manabí', 'Bachillero', 'NACIONAL'),
    ('Manabí', 'Bellavista', 'NACIONAL'),
    ('Manabí', 'Calceta', 'NACIONAL'),
    ('Manabí', 'Canoa', 'NACIONAL'),
    ('Manabí', 'Canuto', 'NACIONAL'),
    ('Manabí', 'Cascol', 'NACIONAL'),
    ('Manabí', 'Cañitas', 'NACIONAL'),
    ('Manabí', 'Charapoto', 'NACIONAL'),
    ('Manabí', 'Cheve', 'NACIONAL'),
    ('Manabí', 'Colón', 'NACIONAL'),
    ('Manabí', 'Crucita', 'NACIONAL'),
    ('Manabí', 'Don Juan', 'NACIONAL'),
    ('Manabí', 'El Matal', 'NACIONAL'),
    ('Manabí', 'El Naranjo', 'NACIONAL'),
    ('Manabí', 'El Rodeo', 'NACIONAL'),
    ('Manabí', 'Flavio Alfaro', 'NACIONAL'),
    ('Manabí', 'Jama', 'NACIONAL'),
    ('Manabí', 'Jaramijo', 'NACIONAL'),
    ('Manabí', 'Junín', 'NACIONAL'),
    ('Manabí', 'La Estancilla', 'NACIONAL'),
    ('Manabí', 'La Sequita', 'NACIONAL'),
    ('Manabí', 'Leonidas Plaza', 'NACIONAL'),
    ('Manabí', 'Lodana', 'NACIONAL'),
    ('Manabí', 'Los Bajos', 'NACIONAL'),
    ('Manabí', 'Machalilla', 'NACIONAL'),
    ('Manabí', 'Mejía', 'NACIONAL'),
    ('Manabí', 'Nuevo Briceño', 'NACIONAL'),
    ('Manabí', 'Paján', 'NACIONAL'),
    ('Manabí', 'Pavón', 'NACIONAL'),
    ('Manabí', 'Pedernales', 'NACIONAL'),
    ('Manabí', 'Pichincha', 'NACIONAL'),
    ('Manabí', 'Playa Prieta', 'NACIONAL'),
    ('Manabí', 'Puerto López', 'NACIONAL'),
    ('Manabí', 'Resbalon', 'NACIONAL'),
    ('Manabí', 'Ricaurte', 'NACIONAL'),
    ('Manabí', 'Rio Chico', 'NACIONAL'),
    ('Manabí', 'Rocafuerte', 'NACIONAL'),
    ('Manabí', 'San Clemente', 'NACIONAL'),
    ('Manabí', 'San Ignacio', 'NACIONAL'),
    ('Manabí', 'San Placido', 'NACIONAL'),
    ('Manabí', 'San Vicente', 'NACIONAL'),
    ('Manabí', 'Sancan', 'NACIONAL'),
    ('Manabí', 'Sesme', 'NACIONAL'),
    ('Manabí', 'Tosagua', 'NACIONAL'),
    ('Manabí', 'Zapallo', 'NACIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Morona Santiago', 'Gualaquiza', 'NACIONAL'),
    ('Morona Santiago', 'Huamboya', 'NACIONAL'),
    ('Morona Santiago', 'Limón Indanza', 'NACIONAL'),
    ('Morona Santiago', 'Logroño', 'NACIONAL'),
    ('Morona Santiago', 'Macas', 'NACIONAL'),
    ('Morona Santiago', 'Méndez', 'NACIONAL'),
    ('Morona Santiago', 'Pablo Sexto', 'NACIONAL'),
    ('Morona Santiago', 'Palora', 'NACIONAL'),
    ('Morona Santiago', 'Sucua', 'NACIONAL'),
    ('Morona Santiago', 'Tiwintza', 'NACIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Napo', 'Archidona', 'NACIONAL'),
    ('Napo', 'Arosemena Tola', 'NACIONAL'),
    ('Napo', 'Baeza', 'NACIONAL'),
    ('Napo', 'Borja', 'NACIONAL'),
    ('Napo', 'Cotundo', 'NACIONAL'),
    ('Napo', 'El Chaco', 'NACIONAL'),
    ('Napo', 'Gonzalo Pizarro', 'NACIONAL'),
    ('Napo', 'Nueva Esperanza', 'NACIONAL'),
    ('Napo', 'Tena', 'NACIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Orellana', 'El Coca', 'NACIONAL'),
    ('Orellana', 'Joya de los Sachas', 'NACIONAL'),
    ('Orellana', 'Loreto', 'NACIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Pastaza', 'Mera', 'NACIONAL'),
    ('Pastaza', 'Puyo', 'NACIONAL'),
    ('Pastaza', 'Santa Clara', 'NACIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Pichincha', 'Cusubamba', 'NACIONAL'),
    ('Pichincha', 'Guayllabamba', 'NACIONAL'),
    ('Pichincha', 'Juan Montalvo', 'NACIONAL'),
    ('Pichincha', 'Machachi', 'NACIONAL'),
    ('Pichincha', 'Nanegalito', 'NACIONAL'),
    ('Pichincha', 'Pedro Vicente Maldonado', 'NACIONAL'),
    ('Pichincha', 'Puerto Quito', 'NACIONAL'),
    ('Pichincha', 'Quinche', 'NACIONAL'),
    ('Pichincha', 'San Miguel de los Bancos', 'NACIONAL'),
    ('Pichincha', 'Tabacundo', 'NACIONAL'),
    ('Pichincha', 'Tambillo', 'NACIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Santa Elena', 'Anconcito', 'NACIONAL'),
    ('Santa Elena', 'Ancón', 'NACIONAL'),
    ('Santa Elena', 'Atahualpa', 'NACIONAL'),
    ('Santa Elena', 'Ayangue', 'NACIONAL'),
    ('Santa Elena', 'Ballenita', 'NACIONAL'),
    ('Santa Elena', 'Barcelona', 'NACIONAL'),
    ('Santa Elena', 'Cadeate', 'NACIONAL'),
    ('Santa Elena', 'Capaes', 'NACIONAL'),
    ('Santa Elena', 'Chanduy', 'NACIONAL'),
    ('Santa Elena', 'Curía', 'NACIONAL'),
    ('Santa Elena', 'El Tambo', 'NACIONAL'),
    ('Santa Elena', 'La Entrada', 'NACIONAL'),
    ('Santa Elena', 'Libertador Bolívar', 'NACIONAL'),
    ('Santa Elena', 'Manglaralto', 'NACIONAL'),
    ('Santa Elena', 'Montañita', 'NACIONAL'),
    ('Santa Elena', 'Oloncito', 'NACIONAL'),
    ('Santa Elena', 'Olón', 'NACIONAL'),
    ('Santa Elena', 'Palmar', 'NACIONAL'),
    ('Santa Elena', 'Prosperidad', 'NACIONAL'),
    ('Santa Elena', 'Punta Barandua', 'NACIONAL'),
    ('Santa Elena', 'Punta Blanca', 'NACIONAL'),
    ('Santa Elena', 'Punta Carnero', 'NACIONAL'),
    ('Santa Elena', 'Punta Centinela', 'NACIONAL'),
    ('Santa Elena', 'San José', 'NACIONAL'),
    ('Santa Elena', 'San Pedro', 'NACIONAL'),
    ('Santa Elena', 'Santa Elena', 'NACIONAL'),
    ('Santa Elena', 'Sinchal', 'NACIONAL'),
    ('Santa Elena', 'Valdivia', 'NACIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Santo Domingo de los Tsáchilas', 'Alluriquín', 'NACIONAL'),
    ('Santo Domingo de los Tsáchilas', 'Las Delicias', 'NACIONAL'),
    ('Santo Domingo de los Tsáchilas', 'Puerto Limón', 'NACIONAL'),
    ('Santo Domingo de los Tsáchilas', 'Valle Hermoso', 'NACIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Sucumbíos', '7 de Julio', 'NACIONAL'),
    ('Sucumbíos', 'Cascales', 'NACIONAL'),
    ('Sucumbíos', 'Lago Agrio', 'NACIONAL'),
    ('Sucumbíos', 'Lumbaqui', 'NACIONAL'),
    ('Sucumbíos', 'Pacayacu', 'NACIONAL'),
    ('Sucumbíos', 'Reventador', 'NACIONAL'),
    ('Sucumbíos', 'Santa Cecilia', 'NACIONAL'),
    ('Sucumbíos', 'Shushufindi', 'NACIONAL'),
    ('Sucumbíos', 'Tarapoa', 'NACIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Tungurahua', 'Ambatillo', 'NACIONAL'),
    ('Tungurahua', 'Cevallos', 'NACIONAL'),
    ('Tungurahua', 'Mocha', 'NACIONAL'),
    ('Tungurahua', 'Patate', 'NACIONAL'),
    ('Tungurahua', 'Pelileo', 'NACIONAL'),
    ('Tungurahua', 'Píllaro', 'NACIONAL'),
    ('Tungurahua', 'Quero', 'NACIONAL'),
    ('Tungurahua', 'Quisapincha', 'NACIONAL'),
    ('Tungurahua', 'Tisaleo', 'NACIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Zamora Chinchipe', '28 de Mayo', 'NACIONAL'),
    ('Zamora Chinchipe', 'Chamico', 'NACIONAL'),
    ('Zamora Chinchipe', 'Cumbaratza', 'NACIONAL'),
    ('Zamora Chinchipe', 'El Pangui', 'NACIONAL'),
    ('Zamora Chinchipe', 'Guadalupe', 'NACIONAL'),
    ('Zamora Chinchipe', 'Guayzimi', 'NACIONAL'),
    ('Zamora Chinchipe', 'Namirez', 'NACIONAL'),
    ('Zamora Chinchipe', 'Palanda', 'NACIONAL'),
    ('Zamora Chinchipe', 'Paquizha', 'NACIONAL'),
    ('Zamora Chinchipe', 'Piuntza', 'NACIONAL'),
    ('Zamora Chinchipe', 'Yantzaza', 'NACIONAL'),
    ('Zamora Chinchipe', 'Zamora', 'NACIONAL'),
    ('Zamora Chinchipe', 'Zumba', 'NACIONAL'),
    ('Zamora Chinchipe', 'Zumbi', 'NACIONAL');
INSERT INTO shipping_destinations (province, city, zone_code) VALUES
    ('Galápagos', 'San Cristóbal', 'GALAPAGOS'),
    ('Galápagos', 'Santa Cruz', 'GALAPAGOS');

-- El pedido guarda cómo se entrega y cuánto costó el envío (el total ya lo incluye)
ALTER TABLE orders
    ADD COLUMN delivery_method VARCHAR(10)   NOT NULL DEFAULT 'SHIPPING',
    ADD COLUMN shipping_cost   NUMERIC(10,2) NOT NULL DEFAULT 0;
ALTER TABLE orders ALTER COLUMN address_id DROP NOT NULL;
