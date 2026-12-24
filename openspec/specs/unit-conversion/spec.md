# unit-conversion Specification

## Purpose

The unit conversion engine of the calculator: categories, units, conversion between them and the entry state of the two value fields, as the Microsoft converter behaves, without Android or UI dependencies.

## Requirements

### Requirement: Categories and units
The engine SHALL offer the categories Volume, Length, Weight, Temperature, Energy, Area, Speed, Time, Power, Data, Pressure and Angle, in upstream order, and for each the non-whimsical units of upstream's table in upstream order, each with an identifier, a name and an abbreviation. Currency, whimsical units and suggested values are not offered.

#### Scenario: Category list
- **WHEN** the categories are listed
- **THEN** they are the twelve above in upstream order and Currency is absent

#### Scenario: Units of a category
- **WHEN** the units of Length are listed
- **THEN** they are upstream's non-whimsical Length units in upstream order (Angstrom, Nanometer, Micron, Millimeter, Centimeter, Meter, Kilometer, Inch, Foot, Yard, Mile, Nautical mile) and no Paperclip, Hand or Jumbo Jet

### Requirement: Default units
Selecting a category SHALL select its default from and to units from the source and target flags of upstream's table, which depend on the region (default US): US customary regions, Fahrenheit regions, GB (Watt instead of Kilowatt, UK teaspoon) and JP, TW, KP and KR (Pyeong added to Area) each change the flags or the unit list as upstream does. The first category selected at start SHALL be Volume.

#### Scenario: Default length, US
- **WHEN** the Length category is selected in the US region
- **THEN** the from unit is Centimeter and the to unit is Inch

#### Scenario: Units remembered per category
- **WHEN** Kilometer to Meter is chosen in Length, Temperature is selected and Length is selected again
- **THEN** the from unit is Kilometer and the to unit is Meter

#### Scenario: Default length, SI region
- **WHEN** the Length category is selected in a region that does not use US customary units
- **THEN** the from unit is Inch and the to unit is Centimeter

#### Scenario: Pyeong
- **WHEN** the Area units are listed in region JP
- **THEN** they include Pyeong; in region US they do not

### Requirement: Conversion
Converting SHALL compute `value*ratio+offset`, or `(value+offset)*ratio` when the unit pair says offset first, in double precision, where the ratio of a non-temperature pair is the source factor divided by the target factor of upstream's table and the Temperature pairs are upstream's explicit ratios and offsets. When from and to have ratio 1 and offset 0 the result text SHALL equal the entered text with trailing zeros trimmed.

#### Scenario: Linear
- **WHEN** `1` is entered with from Kilometer and to Meter
- **THEN** the converted text is `1000`

#### Scenario: Temperature
- **WHEN** `100` is entered with from Celsius and to Fahrenheit
- **THEN** the converted text is `212`

#### Scenario: Temperature, offset first
- **WHEN** `212` is entered with from Fahrenheit and to Celsius
- **THEN** the converted text is `100`

#### Scenario: Same unit
- **WHEN** `1.50` is entered with the same from and to unit
- **THEN** the converted text is `1.5`

### Requirement: Result text
The converted text SHALL follow upstream: results with more than 15 whole digits, or non-zero results below 1e-14, are shown in scientific notation (C++ `scientific`, six decimals); other results are rounded half-even on the exact binary value to a number of decimals that gives 7 to 15 significant digits depending on the entered digits, 15 decimals below 1e-6, and then have trailing zeros and a trailing decimal point removed.

#### Scenario: Large result
- **WHEN** `1` is entered with from Yottabyte and to Megabyte
- **THEN** the converted text is `1.000000e+18`

#### Scenario: Trimmed
- **WHEN** `1` is entered with from Inch and to Centimeter
- **THEN** the converted text is `2.54`

### Requirement: Entry
Entry SHALL follow upstream's command handling: digits append, a leading `0` is replaced by the first digit, one decimal separator is accepted, backspace removes the last character and returns to `0` when nothing is left, and clear sets `0`. Every change SHALL recompute the converted text.

#### Scenario: Decimal entry
- **WHEN** `1`, the decimal separator and `5` are entered
- **THEN** the from text is `1.5`

#### Scenario: Second separator
- **WHEN** `1`, the decimal separator, `5` and the decimal separator are entered
- **THEN** the from text is `1.5`

#### Scenario: Negate before a digit
- **WHEN** negate is pressed in Temperature before any digit and `273` is entered
- **THEN** the from text is `-0273`, because upstream drops a leading `0` but not `-0`

#### Scenario: Backspace to zero
- **WHEN** `7` is entered and backspace is pressed
- **THEN** the from text is `0`

### Requirement: Digit limit and negative values
The entry SHALL hold at most 15 digits; a further digit is dropped and a "maximum digits reached" notice is raised. Negate SHALL toggle a leading minus only in categories that support negative values (Temperature, Power, Angle), and changing to another category SHALL remove a leading minus.

#### Scenario: Digit limit
- **WHEN** sixteen digits are entered
- **THEN** the from text holds the first fifteen and the notice is raised once

#### Scenario: Negate
- **WHEN** `5` is entered and negate is pressed in Temperature, and again in Length
- **THEN** the from text is `-5` in Temperature and `5` in Length

### Requirement: Swap and unit change
Swapping SHALL exchange the from and to units, put the previous converted text in the from field and the previous from text in the to field, and the next digit entered SHALL start a new value instead of appending. Changing a unit SHALL recompute the converted text from the current from text.

#### Scenario: Swap
- **WHEN** `1` is entered from Kilometer to Meter and swap is pressed
- **THEN** from is Meter with text `1000` and to is Kilometer with text `1`

#### Scenario: Digit after swap
- **WHEN** swap has just been pressed and `5` is entered
- **THEN** the from text is `5`

#### Scenario: Unit change
- **WHEN** `1` is entered from Kilometer to Meter and the to unit is changed to Centimeter
- **THEN** the converted text is `100000`

#### Scenario: From unit change
- **WHEN** `12` is entered and the from unit is changed to another unit
- **THEN** the next digit starts a new value instead of appending

### Requirement: Golden vectors
Conversion and entry sequences SHALL be covered by vector files in `testdata/` produced by upstream's converter code built in the oracle, each row with its provenance, and replayed in `:calc-units:test` with exact string comparison and no tolerance.

#### Scenario: Replay
- **WHEN** `:calc-units:test` runs
- **THEN** every vector row is replayed and any difference fails the test with the row id
