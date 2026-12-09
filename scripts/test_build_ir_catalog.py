import unittest
from pathlib import Path

from build_ir_catalog import describe


class CatalogPathMetadataTests(unittest.TestCase):
    def test_converted_csv_uses_brand_and_device_category(self):
        self.assertEqual(
            ("TV", "AOC", "0 189"),
            describe(Path("_Converted_/CSV/A/AOC/TV/0_189.ir")),
        )

    def test_converted_other_projector_uses_projector_category(self):
        self.assertEqual(
            ("Projector", "RIF6", "Remote"),
            describe(Path("_Converted_/Other/Projector/RIF6/Remote.ir")),
        )

    def test_converted_other_brand_without_category(self):
        self.assertEqual(
            ("other", "Maranz", "Marantz main zone"),
            describe(Path("_Converted_/Other/Maranz/Marantz_main_zone.ir")),
        )

    def test_converted_ir_plus_uses_brand_without_letter_folder(self):
        self.assertEqual(
            ("other", "AAXA", "PICO HD"),
            describe(Path("_Converted_/IR_Plus/A/AAXA/PICO HD.ir")),
        )

    def test_regular_database_category_and_brand(self):
        self.assertEqual(
            ("DVB-T", "Manhattan", "Manhattan Remote"),
            describe(Path("DVB-T/Manhattan/Manhattan_Remote.ir")),
        )


if __name__ == "__main__":
    unittest.main()
