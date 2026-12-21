# Prince Anas Platform

Standalone Cloudflare Worker for the Prince Anas Keyboard public website, Telegram publishing bot, and private editorial studio.

## Services
- Public site: /
- Private studio: /studio
- Health check: /health
- Telegram webhook: /telegram/webhook?key=...
- Public release feed: /api/public/releases
- D1 schema: schema.sql

## Cloudflare bindings
- D1 binding: DB -> prince-anas-platform

## Required Worker secrets
- ADMIN_PASSWORD: strong private admin password
- SESSION_SECRET: random 32+ byte secret
- TELEGRAM_BOT_TOKEN: BotFather token
- TELEGRAM_WEBHOOK_SECRET: random secret for webhook URL
- GITHUB_WEBHOOK_SECRET: reserved for signed GitHub webhooks (release polling currently uses GitHub Releases API)

Optional variable:
- TELEGRAM_CHANNEL_ID: defaults to @PrinceAnasApp_Official

## Automation
A five-minute Cron Trigger checks for new GitHub Releases and due scheduled posts. The bot must be a channel administrator with permission to post messages. After adding the secrets, sign in to `/studio`, test the bot connection, then use **ربط البوت بالقناة** to register its webhook. Publish each signed APK as a GitHub Release asset with a semantic version tag such as v1.0.2.

## Security
The dashboard uses a signed HttpOnly/Secure/SameSite=Strict cookie. Passwords and bot tokens are never stored in source control. The dashboard is excluded from indexing. Telegram posts are only sent after an explicit publish action or a configured schedule / new release event.

## Deployment
Create D1 from schema.sql, bind it as DB, add the required secrets, upload worker.js as an ES module Worker, and configure Cron Trigger */5 * * * *.
