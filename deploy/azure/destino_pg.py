"""Identifica el destino local de mantenimiento sin ejecutar el archivo de entorno."""
from pathlib import Path
import re
import sys


def destino(texto):
    config = {}
    for linea in texto.splitlines():
        if not linea.strip() or linea.lstrip().startswith(('#', ';')):
            continue
        clave, sep, valor = linea.partition('=')
        if not sep or not re.fullmatch(r'[A-Z_][A-Z_0-9]*', clave) or clave in config or linea.endswith('\\'):
            raise ValueError
        config[clave] = valor
    url = config.get('CHIBIBOND_DB_URL', '')
    datos = re.fullmatch(r'jdbc:postgresql://(?:127\.0\.0\.1|localhost):([0-9]{1,5})/([A-Za-z0-9_]{1,63})', url)
    if not datos or not 1 <= int(datos[1]) <= 65535:
        raise ValueError
    puerto, base = datos.groups()
    if base.lower() in {'postgres', 'template0', 'template1'}:
        raise ValueError
    if config.get('SPRING_PROFILES_ACTIVE') != 'remoto' or 'SPRING_DATASOURCE_URL' in config:
        raise ValueError
    if config.get('CHIBIBOND_ENTORNO') not in ('demostracion', 'produccion'):
        raise ValueError
    if config['CHIBIBOND_ENTORNO'] == 'produccion':
        if base.lower().endswith(('_demo', '_test')) or base.lower().startswith('hu19_'):
            raise ValueError
        for clave in ('CHIBIBOND_DEMO_HABILITADO', 'CHIBIBOND_CODIGO_DEMO'):
            if config.get(clave) != 'false':
                raise ValueError
    return puerto, base


if __name__ == '__main__':
    try:
        print(*destino(Path('/etc/chibibond/remoto.env').read_text(encoding='utf-8')))
    except (ValueError, OSError):
        sys.exit('Revisa entorno, perfil, URL local y opciones demo en remoto.env. Operación cancelada.')
