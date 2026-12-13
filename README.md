# Avyrenza Mobile

Aplicativo Android (Kotlin + Jetpack Compose) para gestão de assistência técnica: clientes, ordens de serviço, status, orçamento e fotos do equipamento pela câmera. Consome a API REST da pasta `backend/`.

## Como executar

**1. API** (requer Node.js 22.13+)

```bash
cd backend
npm install
npm start
```

**2. App:** abra a pasta `android/` no Android Studio e execute no emulador ou no celular.

## Login

| Usuário | Senha |
|---|---|
| `admin` | `admin123` |
| `tecnico` | `tecnico123` |

## Endereço da API

Na tela de login, toque em **Servidor**:

- Emulador: `http://10.0.2.2:3000` (padrão)
- Celular: `http://IP-DO-COMPUTADOR:3000` (mesma rede Wi-Fi)
