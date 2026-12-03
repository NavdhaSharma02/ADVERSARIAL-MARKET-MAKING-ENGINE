# Synthetic sample data

No real or tournament market dataset is bundled. `configs/sample.json` declares the seeded generator configuration used by make run; it creates the synthetic observations in results/sample.json. The history is downsampled to20-step observations for the sample artifact, with integer-cent midpoint/equity and unit inventory. A seed/config/options replay regenerates complete local events. This is not a compatible historical-data adapter; official data schemas remain unavailable.
