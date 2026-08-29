/**
 * 📡 API REST para MobileSecureApp
 *
 * Endpoints:
 * - POST /syncEvidence - Guarda una evidencia
 * - GET /getEvidences - Obtiene todas las evidencias
 * - GET /getEvidencesByUser - Obtiene evidencias por usuario
 */

const functions = require('firebase-functions');
const admin = require('firebase-admin');
const cors = require('cors')({ origin: true });

// Inicializar Firebase Admin
admin.initializeApp();
const db = admin.firestore();

// ============================================================
// 📤 POST: Sincronizar una evidencia
// ============================================================
exports.syncEvidence = functions.https.onRequest((req, res) => {
    cors(req, res, async () => {
        try {
            // Verificar método HTTP
            if (req.method !== 'POST') {
                return res.status(405).json({
                    success: false,
                    error: 'Método no permitido. Usa POST.'
                });
            }

            const { userId, title, body } = req.body;

            // Validar campos
            if (!userId || !title || !body) {
                return res.status(400).json({
                    success: false,
                    error: 'Faltan campos: userId, title y body son requeridos'
                });
            }

            console.log(`📥 POST recibido - Usuario: ${userId}, Título: ${title}`);

            // Guardar en Firestore
            const docRef = await db.collection('api_evidences').add({
                userId: parseInt(userId),
                title: title,
                body: body,
                timestamp: admin.firestore.FieldValue.serverTimestamp(),
                createdAt: new Date().toISOString()
            });

            // Obtener el documento guardado
            const doc = await docRef.get();
            const data = doc.data();

            // Responder (formato compatible con JSONPlaceholder)
            const response = {
                id: doc.id,
                userId: data.userId,
                title: data.title,
                body: data.body
            };

            console.log(`✅ POST exitoso - ID: ${doc.id}`);

            return res.status(201).json(response);

        } catch (error) {
            console.error('❌ Error en syncEvidence:', error);
            return res.status(500).json({
                success: false,
                error: 'Error interno del servidor'
            });
        }
    });
});

// ============================================================
// 📥 GET: Obtener todas las evidencias
// ============================================================
exports.getEvidences = functions.https.onRequest((req, res) => {
    cors(req, res, async () => {
        try {
            // Verificar método HTTP
            if (req.method !== 'GET') {
                return res.status(405).json({
                    success: false,
                    error: 'Método no permitido. Usa GET.'
                });
            }

            console.log('📥 GET recibido - Obteniendo todas las evidencias');

            // Obtener todas las evidencias (ordenadas por fecha descendente)
            const snapshot = await db.collection('api_evidences')
                .orderBy('timestamp', 'desc')
                .limit(100)
                .get();

            const evidences = [];
            snapshot.forEach(doc => {
                const data = doc.data();
                evidences.push({
                    id: doc.id,
                    userId: data.userId,
                    title: data.title,
                    body: data.body
                });
            });

            console.log(`✅ GET exitoso - ${evidences.length} evidencias encontradas`);

            return res.status(200).json(evidences);

        } catch (error) {
            console.error('❌ Error en getEvidences:', error);
            return res.status(500).json({
                success: false,
                error: 'Error interno del servidor'
            });
        }
    });
});

// ============================================================
// 📥 GET: Obtener evidencias por usuario
// ============================================================
exports.getEvidencesByUser = functions.https.onRequest((req, res) => {
    cors(req, res, async () => {
        try {
            // Verificar método HTTP
            if (req.method !== 'GET') {
                return res.status(405).json({
                    success: false,
                    error: 'Método no permitido. Usa GET.'
                });
            }

            const userId = req.query.userId;

            if (!userId) {
                return res.status(400).json({
                    success: false,
                    error: 'Falta parámetro: userId es requerido'
                });
            }

            console.log(`📥 GET recibido - Usuario: ${userId}`);

            // Obtener evidencias por userId
            const snapshot = await db.collection('api_evidences')
                .where('userId', '==', parseInt(userId))
                .orderBy('timestamp', 'desc')
                .get();

            const evidences = [];
            snapshot.forEach(doc => {
                const data = doc.data();
                evidences.push({
                    id: doc.id,
                    userId: data.userId,
                    title: data.title,
                    body: data.body
                });
            });

            console.log(`✅ GET exitoso - ${evidences.length} evidencias para usuario ${userId}`);

            return res.status(200).json(evidences);

        } catch (error) {
            console.error('❌ Error en getEvidencesByUser:', error);
            return res.status(500).json({
                success: false,
                error: 'Error interno del servidor'
            });
        }
    });
});

// ============================================================
// 🏠 Ruta raíz (para probar que la API funciona)
// ============================================================
exports.apiRoot = functions.https.onRequest((req, res) => {
    cors(req, res, () => {
        res.status(200).json({
            name: 'MobileSecureApp API',
            version: '1.0.0',
            endpoints: [
                { method: 'POST', path: '/syncEvidence', description: 'Guardar una evidencia' },
                { method: 'GET', path: '/getEvidences', description: 'Obtener todas las evidencias' },
                { method: 'GET', path: '/getEvidencesByUser?userId=1', description: 'Obtener evidencias por usuario' }
            ],
            status: '🟢 API funcionando correctamente'
        });
    });
});