import contextlib
import importlib.util
import io
import json
from html.parser import HTMLParser
from pathlib import Path
import subprocess
import sys
import unittest
from unittest.mock import patch, Mock

ROOT = Path(__file__).resolve().parents[3]


class Scripts(HTMLParser):
    def __init__(self):
        super().__init__()
        self.source = None
        self.scripts = []

    def handle_starttag(self, tag, attrs):
        if tag == 'script' and 'src' not in dict(attrs):
            self.source = []

    def handle_data(self, data):
        if self.source is not None:
            self.source.append(data)

    def handle_endtag(self, tag):
        if tag == 'script' and self.source is not None:
            self.scripts.append(''.join(self.source))
            self.source = None


class Tests(unittest.TestCase):
    def test_scripts_internos(self):
        count = 0
        for page in (ROOT / 'src/main/resources/static').glob('*.html'):
            parser = Scripts()
            parser.feed(page.read_text(encoding='utf8'))
            parser.close()
            self.assertIsNone(parser.source, page.name)
            for source in parser.scripts:
                with self.subTest(page=page.name):
                    subprocess.run(['node', '--check'], input=source.encode(), check=True)
                count += 1
        self.assertGreater(count, 0)

    def test_resumen_sin_claves(self):
        spec = importlib.util.spec_from_file_location('demo', ROOT / 'deploy/azure/preparar-demo.py')
        demo = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(demo)
        demo.psql = Mock(side_effect=[json.dumps(dict(base=demo.BASE, usuarios=[])),
                                     '{"creadas":["TS-002"]}\n{}'])
        fake = Mock()
        fake.hashpw.return_value = b'hash-ficticio'
        claves = ['prueba-interna-0001', 'prueba-interna-0002', 'prueba-interna-0003']
        out = io.StringIO()
        with patch.dict(sys.modules, {'bcrypt': fake}), patch.object(sys.stdin, 'isatty', return_value=True), \
             patch.object(sys, 'argv', ['demo', '--aplicar', '--confirmar', 'CHIBIBOND_DEMO_AUTORIZADA']), \
             patch.object(demo.getpass, 'getpass', side_effect=claves), contextlib.redirect_stdout(out):
            demo.main()
        self.assertEqual(json.loads(out.getvalue())['cuentasNuevas'],
                         [dict(identificador='TS-002', rol='TRABAJADOR_SOCIAL')])
        for valor in claves:
            self.assertNotIn(valor, out.getvalue())


if __name__ == '__main__':
    unittest.main()
