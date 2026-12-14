from pathlib import Path
from tempfile import TemporaryDirectory
import unittest
from unittest.mock import Mock, patch
from zipfile import ZipFile

import stack


class StackTests(unittest.TestCase):
    @patch.object(stack, "JAVA", {"gateway": 8081})
    def test_rejects_mixed_grpc_versions(self):
        with TemporaryDirectory() as directory, patch.object(stack, "BACKEND", Path(directory)):
            gateway = Path(directory) / "gateway"
            (gateway / "target").mkdir(parents=True)
            (gateway / "pom.xml").write_text(
                "<project><properties><grpc.version>1.72.0</grpc.version></properties></project>"
            )
            with ZipFile(gateway / "target/gateway-1.jar", "w") as jar:
                jar.writestr("BOOT-INF/lib/grpc-netty-1.72.0.jar", b"")
                jar.writestr("BOOT-INF/lib/grpc-core-1.53.0.jar", b"")
            with self.assertRaisesRegex(RuntimeError, "1.53.0"):
                stack.packages()

    @patch("stack.HTTPConnection")
    def test_http_requires_correct_service_and_ready_status(self, connection):
        response = connection.return_value.getresponse.return_value
        for status, body, expected in [(404, b"user", False), (503, b"user", False),
                                       (200, b"note", False), (200, b"user", True)]:
            with self.subTest(status=status, body=body):
                response.status = status
                response.read.return_value = body
                self.assertEqual(stack.probe(("user", 8084)), expected)
        connection.return_value.request.assert_called_with("GET", "/_dev/ready")

    @patch("stack.HTTPConnection")
    def test_auth_uses_public_home(self, connection):
        response = connection.return_value.getresponse.return_value
        response.status = 200
        response.read.return_value = "认证服务运行中".encode()
        self.assertTrue(stack.probe(("auth", 8080)))
        connection.return_value.request.assert_called_with("GET", "/")

    @patch("stack.probe", return_value=True)
    def test_dead_child_cannot_be_masked_by_another_process(self, probe):
        child = Mock()
        child.poll.return_value = 1
        with self.assertRaisesRegex(RuntimeError, "gateway"):
            stack.check({"gateway": 8081}, 300, {"gateway": child})

    @patch("stack.probe", return_value=False)
    def test_failure_reports_all_unavailable_ports(self, probe):
        with self.assertRaisesRegex(RuntimeError, "auth:8080.*gateway:8081"):
            stack.check({"auth": 8080, "gateway": 8081})

    @patch("stack.packages", return_value={"gateway": "test.jar"})
    @patch("stack.check", side_effect=[None, RuntimeError("timeout")])
    @patch("stack.launch")
    def test_timeout_rolls_back_new_process_and_preserves_existing_vite(self, launch, check, packages):
        child = Mock()
        child.poll.return_value = None
        def record(children, name, command, cwd):
            children[name] = child
        launch.side_effect = record
        with self.assertRaisesRegex(RuntimeError, "timeout"):
            stack.run_apps("java", "vite", reuse=True)
        launch.assert_called_once()
        child.terminate.assert_called_once()
        child.wait.assert_called_once()


if __name__ == "__main__":
    unittest.main()
