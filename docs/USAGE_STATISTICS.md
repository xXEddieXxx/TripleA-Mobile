# Usage statistics (plan)

Goal: see roughly how many devices open the app per day. The download counts of the GitHub
releases only show installs and updates.

## Decision

- **Count only.** The app sends no ID and no device data, and the server stores no IP. Once per
  day the app sends one empty request, and the server adds one to that day's counter.
- **Opt-in.** A setting that is off by default. This follows DSGVO and TDDDG: an IP address counts
  as personal data, and storing anything on the device needs care.
- **Result:** devices per day. Monthly users and returning users cannot be counted this way.
  That is enough to answer "how many people use it".

Order of work: the privacy policy and the counting endpoint first, then the app.

## 1. Privacy policy

The app has no privacy policy yet. It already contacts GitHub (update check, map downloads) and
other map and forum sites (Play by Forum). It needs one before the usage statistics can ship, and
again for a future Play Store listing.

- [ ] Write it, as a README section or its own page. It covers:
  - what the app sends and where: the GitHub API and releases, map downloads, Play by Forum
    sites, and the optional usage ping
  - what is stored on the device
  - that nothing personal is collected
- [ ] Link it from the app (About and Settings) and from the README.
- [ ] Keep it in step when a new network feature is added (add a note in `DEVELOPMENT.md`).

## 2. Counting endpoint (Cloudflare Worker)

A tiny always-on endpoint that counts app opens per day. The multiplayer server cannot do this
job: it is not always running, because the mini PC deploy is paused.

- [ ] Create a Cloudflare account (the owner does this) and a Worker on the free plan.
- [ ] `POST /ping` adds one to today's counter (date in UTC) in KV or D1. It stores no IP, user
  agent or body, and sets no cookie.
- [ ] Add a way to read the counts: `GET /stats` behind a secret token, or reading KV/D1 in the
  dashboard.
- [ ] Add a basic abuse limit (a Cloudflare rate limiting rule) so a script cannot inflate the
  numbers.
- [ ] Keep the Worker source in this repo or in the server repo, with deploy notes in
  `DEVELOPMENT.md`.

## 3. Daily ping from the app, with an opt-in setting

Needs the endpoint and the privacy policy first.

- [ ] Settings: an "Anonymous usage statistics" switch, off by default, with a one-line
  explanation and a link to the privacy policy.
- [ ] On app start, only when the switch is on: if no ping was sent today, send one `POST /ping`
  with no body and store today's date on the device. Send it in the background, ignore failures
  and do not retry.
- [ ] The request carries no ID, no device data and no game data.
- [ ] Ping from release builds only, or use a separate counter for dev builds, so testing does not
  change the numbers.
- [ ] Mention it in the README and in `DEVELOPMENT.md` (security and privacy notes).
