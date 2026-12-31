#!/usr/bin/env python3
"""Testes do C-CATALOG (ISSUE-25 / #54): dataset, filtros, regra de decisão e resumo. Sem bases de dados."""
from __future__ import annotations

import re
import sys
import unittest
from pathlib import Path

LOAD_DIR = Path(__file__).resolve().parent
sys.path.insert(0, str(LOAD_DIR))

import catalog_search as catalog  # noqa: E402
from measure_propagation_lag import is_valid_isbn13  # noqa: E402


class CatalogSearchTest(unittest.TestCase):
    def test_dataset_is_reproducible_and_valid(self):
        books = catalog.generate_books(500, list(range(1, 10)))
        self.assertEqual(books, catalog.generate_books(500, list(range(1, 10))))
        self.assertEqual(len({b["isbn"] for b in books}), 500)
        self.assertEqual(len({b["title"] for b in books}), 500, "com títulos iguais, a ordem podia variar")
        self.assertTrue(all(is_valid_isbn13(b["isbn"]) and len(b["title"]) <= 128 for b in books))
        self.assertTrue(all(len(set(b["authors"])) == len(b["authors"]) for b in books))

    def test_filters_are_the_ones_of_the_load_mix(self):
        block = re.search(r"SEARCH_FILTERS = \[(.*?)\];", (LOAD_DIR / "load-mix.js").read_text(encoding="utf-8"), re.S)
        self.assertEqual(re.findall(r"(\w+): '([^']*)'", block.group(1)), catalog.FILTERS)

    def test_decision_needs_ranges_without_overlap(self):
        self.assertEqual(catalog.decide([1, 2, 3], [4, 5, 6]), "mongodb")
        self.assertEqual(catalog.decide([4, 5, 6], [1, 2, 3]), "postgresql")
        self.assertEqual(catalog.decide([1, 2, 5], [4, 5, 6]), "empate")
        self.assertEqual(catalog.decide([2, 2, 2], [2, 2, 2]), "empate")

    def test_order_alternates(self):
        self.assertEqual(catalog.order_of(1), catalog.order_of(2)[::-1])
        self.assertEqual(catalog.order_of(1), catalog.order_of(3))

    def test_summary(self):
        run = {"p50": 1.0, "p95": 2.0, "filters": {"title=O ": {"p50": 1.0, "p95": 2.0}}}
        slow = {"p50": 3.0, "p95": 9.0, "filters": {"title=O ": {"p50": 3.0, "p95": 9.0}}}
        text = catalog.to_markdown({
            "books": {"postgresql": 5010, "mongodb": 5010}, "repetitions": 1, "measured_per_filter": 200, "warmup": 50,
            "runs": {"mongodb": [run], "postgresql-indices": [slow], "postgresql-servico": [slow]},
            "decision": "mongodb", "decision_without_indexes": "mongodb"})
        self.assertIn("| MongoDB | 1.00 | 2.00 (2.00–2.00) |", text)
        self.assertIn("o MongoDB ganha", text)


if __name__ == "__main__":
    unittest.main()
