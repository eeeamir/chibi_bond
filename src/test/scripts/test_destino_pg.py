import sys
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
sys.path.insert(0, str(ROOT / 'deploy/azure'))
from destino_pg import destino

DEMO = (ROOT / 'deploy/azure/remoto.env.example').read_text(encoding='utf8')
PROD = DEMO.replace('ENTORNO=demostracion', 'ENTORNO=produccion').replace('5432/chibibond_demo', '5544/chibibond_prod')


class DestinoTest(unittest.TestCase):
    def test_plantilla(self):
        self.assertEqual(destino(DEMO), ('5432', 'chibibond_demo'))

    def test_produccion(self):
        self.assertEqual(destino(PROD), ('5544', 'chibibond_prod'))

    def test_configuracion_invalida(self):
        for original, cambio in [('5544', '65536'), ('127.0.0.1', 'db.example.org'),
                                 ('chibibond_prod', 'chibibond_demo'), ('chibibond_prod', 'postgres'),
                                 ('produccion', ''), ('CODIGO_DEMO=false', 'CODIGO_DEMO=true'),
                                 ('DEMO_HABILITADO=false', 'DEMO_HABILITADO=true')]:
            with self.subTest(campo=original), self.assertRaises(ValueError):
                destino(PROD.replace(original, cambio))

    def test_sin_ambiguedad(self):
        for extra in ['SPRING_DATASOURCE_URL=otra', 'CHIBIBOND_ENTORNO=demostracion']:
            with self.assertRaises(ValueError):
                destino(PROD + '\n' + extra)

    def test_scripts_comparten_destino(self):
        for name in ['actualizar.sh', 'respaldo.sh']:
            script = (ROOT / 'deploy/azure' / name).read_text(encoding='utf8')
            self.assertIn('destino_pg.py', script)
            self.assertNotIn('chibibond_demo', script)
            self.assertIn('-p "$puerto" -d "$base"', script)


if __name__ == '__main__':
    unittest.main()
