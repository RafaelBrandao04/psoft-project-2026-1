"""Testes do resumo por patamares (python -m unittest discover -s Projeto_2/campaigns/load -p 'test_*.py')."""
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from summarize_stages import parse_stages, stage_of, summarize  # noqa: E402


class SummarizeStagesTest(unittest.TestCase):
    def test_stage_boundaries(self):
        stages = parse_stages("10:20,5:60")
        self.assertEqual([stage_of(t, stages) for t in (0, 9.9, 10, 14.9, 15)], [0, 0, 1, 1, None])

    def test_each_request_counts_in_its_stage(self):
        with tempfile.TemporaryDirectory() as tmp:
            run = Path(tmp)
            rows = ["http_req_duration,1000,10", "http_req_duration,1009,30", "http_req_failed,1009,1",
                    "http_req_duration,1010,500", "dropped_iterations,1012,7", "http_req_duration,1099,9999"]
            (run / "k6-timeseries.csv").write_text("metric_name,timestamp,metric_value\n" + "\n".join(rows), encoding="utf-8")
            (run / "container-metrics.csv").write_text(
                "timestamp_utc,source,service_or_container,cpu_pct\n"
                "1970-01-01T00:16:45Z,docker_stats,lms-staging_authnusers.1.x,40\n"
                "1970-01-01T00:16:45Z,docker_stats,lms-staging_authnusers.2.y,60\n"
                "1970-01-01T00:16:45Z,docker_stats,lms-staging_gateway.1.z,20\n", encoding="utf-8")
            table = summarize(run, parse_stages("10:20,5:60")).splitlines()[4:]
        self.assertEqual(table[0], "| 20 | 0.2 | 20.0 | 29.0 | 29.8 | 1 | 0 | `authnusers` 50 % |")
        self.assertEqual(table[1], "| 60 | 0.2 | 500.0 | 500.0 | 500.0 | 0 | 7 | `—` 0 % |")


if __name__ == "__main__":
    unittest.main()
