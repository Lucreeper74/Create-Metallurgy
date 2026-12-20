# Create Metallurgy - v1.0.4

### Additions
- Added Tundish
- Added Molten Metal Drop/Spark particles
- Added Config with a few entries already  TODO: ADD WORLDGEN DISABLE OPTION
- Added recipe filtering slot on casting blocks
- TODO: ADD STEEL AND OBDURIUM NUGGET

### Bug Fixes
- Fixed division by 0 when using Goggle on Foundry #159
- Fixed Wolframite Ore incorrect block sound #163
- Fixed Entity ingredient rendering in JEI/EMI
- Fixed compatibility molten metal bucket capability
- Fixed Ladle fluid rendering on belt
- Fixed Light Bulb network update behavior #176 / #174
- Fixed Ladle entity filling by faucet #117
- Fixed Ladle being destroyed when inserted in packager #150
- Fixed Ladle Filter tooltip when comparator disabled

### Gameplay Changes
- Adjusted faucet fluid stream width
- Faucet can no longer float in the air
- Adjusted Foundry ponder scene
- Light Bulbs now independent when no frequency set
- Fixed incorrect tag for Coal Coke Blocks #155
- Added a real bucket behavior to ladles #118
- Adjusted default Faucet flowrate

### Art Changes
- Lower the Faucet model by one pixel to be centered
- Faucet fluid texture is now flowing instead of still
- Updated Foundry Mixer texture to the new copper palette

### API Changes

### Compatibility/Dependencies
- Fixed compatibility recipes (Tungsten Wires and experience nugget casting)
- Added Experience block casting with C:Enchantment Industry #148
- Updated to NeoForge 21.1.228