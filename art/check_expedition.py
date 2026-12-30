"""Verify the shipped game assets with python art/check_expedition.py path/to/mod.jar."""
import json
from pathlib import Path
import struct
import sys
import zipfile


def check(jar):
    prefix = 'assets/gman_morph/'

    def data(path):
        return json.loads(jar.read(prefix + path))

    def dimensions(texture):
        header = jar.read(prefix + 'textures/' + texture + '.png')[:24]
        assert header[:8] == b'\x89PNG\r\n\x1a\n', texture
        return struct.unpack('>II', header[16:])

    labels = [data('lang/' + locale + '.json') for locale in ('ru_ru', 'en_us')]

    def translated(key):
        for lang in labels:
            assert lang.get(key), key

    assert not any('/dev/Preview' in name for name in jar.namelist())
    for atlas in ('expedition', 'expedition_glow'):
        assert dimensions('entities/' + atlas) == (256, 128)
    for name in ('infected_titan_tv', 'canyon_reaper', 'sky_sentry', 'void_prism', 'siege_walker'):
        model = data('geo/' + name + '.geo.json')['minecraft:geometry'][0]
        assert model['description']['identifier'] == 'geometry.' + name
        bones = set()
        for bone in model['bones']:
            assert bone.get('parent', 'root') in bones or bone['name'] == 'root'
            assert bone['name'] not in bones
            bones.add(bone['name'])
            for cube in bone['cubes']:
                assert min(cube['size']) > 0
                for uv in cube['uv'].values():
                    assert all(0 <= pos < pos + size <= bound for pos, size, bound
                               in zip(uv['uv'], uv['uv_size'], (256, 128)))
        clips = data('animations/' + name + '.animation.json')['animations']
        for clip in ('idle', 'walk', 'attack'):
            assert clips[clip]['bones'].keys() <= bones, (name, clip)
        assert data('models/item/' + name + '_spawn_egg.json')['parent'].endswith('template_spawn_egg')
        translated('entity.gman_morph.' + name)
        translated('item.gman_morph.' + name + '_spawn_egg')
    for name in ('infected_titan_tv', 'canyon_reaper'):
        translated('char.gman_morph.' + name)
        for i in range(4):
            translated(f'skill.gman_morph.{name}.{i}')
    for name in ('canyon', 'sky', 'crater', 'valley'):
        for suffix in ('', '.build', '.sub', '.nav'):
            translated('landmark.gman_morph.' + name + suffix)
    for name in ('divine_blade', 'divine_pickaxe', 'void_shard'):
        translated('tip.gman_morph.' + name)
        translated('item.gman_morph.' + name)
        assert data('models/item/' + name + '.json')['textures']['layer0'] == 'gman_morph:item/' + name
        assert dimensions('item/' + name) == (16, 16)
    for lang in labels:
        assert lang['gui.gman_morph.infected_stats'].count('%s') == 3
        assert lang['gui.gman_morph.fly_yes'].split(':')[0] not in lang['gui.gman_morph.infected_stats']


if __name__ == '__main__':
    with zipfile.ZipFile(Path(sys.argv[1])) as file:
        check(file)
    print('Expedition assets OK')
