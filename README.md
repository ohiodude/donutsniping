# Donut Pay (Fabric 1.21.11, client-side only)

Press **\\** in game to open the menu.

- **Payments**: reactions for money you receive. Under $1M: small card. $1M+: card with the payer's head. $10M+: fireworks and big text. $100M+: a bigger show (rings, confetti, edge glow, 10s). $1B+: rocket, thank-you message, 10s. Every card slides in from the top.
- **Auction**: pick an item, minimum price, length and payments. The item bobs and turns with a sparkle ring, a timer above it and a timer panel.
- **Profit**: net of money received minus money sent. Green / red / white. Turn Profit off to get a "Total" above the XP bar.
- **Animations**: arm speed for swinging, mining and placing; held item size, position, tilt, glint, or show a different item model.
- **Configure**: menu colors, opacity, roundness, outline.

It only reads messages the server already sent to you and draws on your own screen. It never sends anything to the server.

Payment detection uses two editable patterns (Payments > Detection). If your server words payments differently, edit them there.

## Build
Push this folder to GitHub (the workflow in `.github/workflows/build.yml` builds it) and download the `donutpay-jar` artifact, or run `gradle build` locally with JDK 21. The jar is `build/libs/donutpay-1.3.0.jar`.

## Sniper (new)
Menu > Sniper. Add items to the watch list, set "Buy at or below" (a % of market value), then press **]** to switch it on. It checks the auction house every 10-30 seconds (adjustable). **Auto-buy** sends `/ah` and clicks the listing and confirm button for you; **Alert only** just tells you about deals. Set the price limit and session budget first. This is automation: check your server's rules before using it.

### Relisting
Sniper > "List bought items on the auction". After a purchase it waits for the item, then lists it at the market value, or undercuts it by a set % but never below your minimum profit (after the fee). It never lists at a loss. The sell command and price format are editable because I don't know Donut's exact wording.
