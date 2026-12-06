import { io } from 'socket.io-client';

const url = process.env.DELIVERY_URL ?? 'http://localhost:8094';
const tourneeId = process.argv[2] ?? '8';

let latitude = 33.5731;
let longitude = -7.5898;

const token = process.env.DRIVER_TOKEN;
if (!token) {
  console.error("Jeton manquant : faites d'abord  $env:DRIVER_TOKEN = $chauffeur");
  process.exit(1);
}

const socket = io(url, { auth: { token } });

socket.once('connect', () => {
  console.log(`Chauffeur connecté (${socket.id}), tournée ${tourneeId}`);

  setInterval(async () => {
    latitude += (Math.random() - 0.3) * 0.001;
    longitude += (Math.random() - 0.3) * 0.001;

    const ack = await socket.emitWithAck('gps:update', { tourneeId, latitude, longitude });
    if (ack.ok) {
      console.log(`Position envoyée : ${latitude.toFixed(5)}, ${longitude.toFixed(5)}`);
    } else {
      console.error('Refusée :', ack);
    }
  }, 2000);
});

socket.on('notification', (notification: { type: string; message: string }) => {
  console.log(`🔔 Notification ${notification.type} : ${notification.message}`);
});

socket.on('connect_error', (err) => {
  console.error('Connexion impossible :', err.message);
});
