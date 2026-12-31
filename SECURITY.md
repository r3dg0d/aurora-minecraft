# Security

Report vulnerabilities privately through the repository's **Security → Report a vulnerability** form. Please don't open a public issue. Only the latest release is supported.

What AURORA does and does not do:

- It makes no network requests and collects no telemetry.
- It reads its own `config/aurora/` folder and, only when the desktop theme is selected, one colour file. That file is parsed as data; nothing in it is ever executed.
- It writes only to `config/aurora/`.
- Themes and imported settings are data. Values are validated and clamped, and themes cannot name programs or web addresses.
- Chat is only restyled on screen. It is never stored or sent anywhere.
- The pause menu shows a server's name from your list, never its address.

Extensions are ordinary Fabric mods and have the same access as any other mod. Install only ones you trust.
