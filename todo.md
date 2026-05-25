# CodeAssist Tasks

- [x] Demolish traditional Android OptionsMenu implementations.
- [x] Relocate global system application preferences trigger into modern high-visibility upper header actions block.
- [x] Inject modern One UI Pill-Style Primary Action Controller Button anchored cleanly inside viewport bottom interaction range.
- [x] Convert Settings screen and list items to follow modern One UI rounded card containers and custom visual hierarchy.
- [x] Style dialog frames dynamically to prevent harsh edge-to-edge system themes and add clear text context.
- [x] Fix SMS receiver multi-part message fragmentation bug.
- [x] Add null safety for getOriginatingAddress in SMS parser.
- [x] Add null check for PDUs array in SMSReceiver to prevent NullPointerException.
- [x] Add empty/null validation for divided message parts and recipient numbers in SMSSender.
- [x] Fix potential JsonSyntaxException crashes when reading corrupt preferences in RecipientListItem.
- [x] Expand input sanitization regex to support email addresses and complex sender IDs without corruption.

## Backlog: Rule Engine Enhancements
- [x] Implement Regex Pattern Matching for sender numbers and message body.
- [x] Add Body Text Filtering (whitelist/blacklist keywords).
- [x] Introduce Scheduled Forwarding constraints (Time-of-Day, Day-of-Week).
- [x] Enable Rule Prioritization via manual reordering controls (Move Up/Down).

## Backlog: Settings & Customization
- [x] Add Dual-SIM Routing toggle.
- [ ] Implement Rate Limiting & Loop Protection.
- [ ] Create Prefix/Suffix Customization with raw text input and variables.
- [ ] Build Local Execution Logs with auto-prune setting.