## MODIFIED Requirements

### Requirement: Keys within reach of the thumb
In the scientific keypad, the 5×4 numeric block SHALL use the same key layout as Standard mode (`CE`/`C`, `⌫`, `%`, `÷` on row 1; `7`, `8`, `9`, `×` on row 2; `4`, `5`, `6`, `−` on row 3; `1`, `2`, `3`, `+` on row 4; `±`, `0`, `.`, `=` on row 5), anchored to the right edge on windows 600 dp wide or more and at the bottom on narrow windows. `CE` and `C` SHALL share the smart toggle behavior of Standard mode (`CE` when `canClearEntry == true`, otherwise `C`).

#### Scenario: Bottom row
- **WHEN** the scientific keypad is shown
- **THEN** the 5×4 numeric block has `CE`/`C`, `⌫`, `%`, `÷` on its top row and `±`, `0`, `.`, `=` on its bottom row
