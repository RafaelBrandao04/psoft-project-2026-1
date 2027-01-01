"""Testes dos gráficos da carga (python -m unittest discover -s Projeto_2/campaigns/load -p 'test_*.py')."""
import sys
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import plot_load  # noqa: E402


class PlotLoadTest(unittest.TestCase):
    def test_saved_charts_match_the_data(self):
        for name, render in plot_load.CHARTS.items():
            with self.subTest(name):
                saved = (plot_load.RESULTS / "charts" / name).read_text(encoding="utf-8")
                self.assertEqual(saved, render())
                ET.fromstring(saved)

    def test_operations_use_the_three_official_repetitions(self):
        median, low, high = plot_load.operation_p95("p1", "peak", "op_login_ms")
        self.assertEqual((median, low, high), (222.28, 198.27, 455.26))

    def test_staircase_stages(self):
        self.assertEqual([row[0] for row in plot_load.stages()], [60, 100, 140, 180, 220])

    def test_portuguese_numbers(self):
        self.assertEqual(plot_load.number(4107), "4 107")
        self.assertEqual(plot_load.number(1056.6, 1), "1 056,6")


if __name__ == "__main__":
    unittest.main()
