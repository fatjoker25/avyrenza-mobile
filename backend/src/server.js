import { networkInterfaces } from 'node:os';
import { openDb } from './db.js';
import { createApp } from './app.js';
import { seedSeVazio } from './seed.js';

const PORT = Number(process.env.PORT ?? 3000);
const db = openDb();
seedSeVazio(db);

createApp(db).listen(PORT, '0.0.0.0', () => {
  console.log(`Avyrenza API ouvindo na porta ${PORT}`);
  console.log(`  Emulador Android: http://10.0.2.2:${PORT}`);
  for (const nets of Object.values(networkInterfaces())) {
    for (const n of nets ?? []) {
      if (n.family === 'IPv4' && !n.internal) console.log(`  Celular na mesma rede: http://${n.address}:${PORT}`);
    }
  }
});
