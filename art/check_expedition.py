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
    mixins = json.loads(jar.read('gman_morph.mixins.json'))
    assert {'BattlePieceMixin', 'DropFigureMixin', 'GiantContactMixin'} <= set(mixins['mixins'])
    assert {'FigureItemMixin', 'GiantCameraMixin'} <= set(mixins['client'])
    refs = json.loads(jar.read('gman_morph.refmap.json'))['mappings']
    for name in ('FigureItemMixin', 'DropFigureMixin', 'GiantCameraMixin', 'GiantContactMixin'):
        assert refs.get('com/skibidicraft/gmanmorph/mixin/' + name), name
    for key in ('creativetab.gman_morph.figures', 'gui.gman_morph.figure_throw', 'entity.gman_morph.thrown_figure'):
        translated(key)
    for name in ('battle/BattleSetup', 'battle/BattleSetupEvents', 'battle/BattleBoards',
                 'entity/GiantBodies', 'mixin/GiantContactMixin', 'mixin/GiantCameraMixin',
                 'battle/FigureThrows', 'entity/ThrownFigure', 'item/Figures', 'client/gui/FigureTooltip',
                 'client/render/FigureRenderer', 'mixin/FigureItemMixin', 'mixin/DropFigureMixin',
                 'network/S2CSetupPacket', 'network/S2CPiecePacket', 'mixin/BattlePieceMixin'):
        assert 'com/skibidicraft/gmanmorph/' + name + '.class' in jar.namelist()
    lineup = {k for lang in labels for k in lang if '.setup_' in k or k.endswith('.dir_tab_setup')}
    for key in lineup:
        translated(key)
        assert labels[0][key].count('%s') == labels[1][key].count('%s'), key
    for action in ('red', 'blue', 'start', 'pause', 'undo', 'clear'):
        translated('gui.gman_morph.setup_' + action)
    for result in ('red_won', 'blue_won', 'draw', 'need_both', 'out_of_range'):
        translated('msg.gman_morph.setup_' + result)
    for atlas in ('expedition', 'expedition_glow'):
        assert dimensions('entities/' + atlas) == (256, 128)
    for name in ('infected_titan_tv', 'canyon_reaper', 'sky_sentry', 'void_prism', 'siege_walker', 'astro_obliterator', 'astro_bastion'):
        model = data('geo/' + name + '.geo.json')['minecraft:geometry'][0]
        assert model['description']['identifier'] == 'geometry.' + name
        bounds = (model['description']['texture_width'], model['description']['texture_height'])
        if name == 'astro_obliterator':
            for suffix in ('', '_glow'):
                assert dimensions('entities/' + name + suffix) == bounds == (256, 256)
            parts = {b['name']: b['cubes'] for b in model['bones']}
            assert parts['cistern'] and all(c['origin'][2] > 0 for c in parts['cistern'])
            assert parts['sealed_core'] and all(c['origin'][2] < 0 for c in parts['sealed_core'])
            tips = set()
            for group in ('inner', 'outer'):
                for side in ('left', 'right'):
                    for c in parts[group + '_' + side]:
                        if c['uv']['north']['uv'] == [128, 32]:
                            x, y, z = c['origin']
                            tips.add((x + c['size'][0] / 2, y + c['size'][1] / 2, z))
            assert tips == {(s*x, y, z) for s in (-1, 1) for x, y, z in [(28, 13, -29), (45, 14, -24)]}
            ys = [(c['origin'][1], c['origin'][1]+c['size'][1]) for part in parts.values() for c in part]
            assert min(a for a, _ in ys) == 0 and max(b for _, b in ys) == 48
        else:
            assert bounds == (256, 128)
        bones = set()
        for bone in model['bones']:
            assert bone.get('parent', 'root') in bones or bone['name'] == 'root'
            assert bone['name'] not in bones
            bones.add(bone['name'])
            for cube in bone['cubes']:
                assert min(cube['size']) > 0
                for uv in cube['uv'].values():
                    assert all(0 <= pos < pos + size <= bound for pos, size, bound
                               in zip(uv['uv'], uv['uv_size'], bounds))
        clips = data('animations/' + name + '.animation.json')['animations']
        for clip in ('idle', 'walk', 'attack'):
            assert clips[clip]['bones'].keys() <= bones, (name, clip)
        if name == 'astro_bastion':
            for suffix in ('', '_glow'):
                assert dimensions('entities/' + name + suffix) == bounds
            parts = {b['name']: b['cubes'] for b in model['bones']}
            assert parts['blade'] and parts['head']
            assert all(c['origin'][0] < -31 for c in parts['blade'])
            for side, x in [('leftArm', 31), ('rightArm', -31)]:
                assert clips['attack']['bones'][side]['position']
                tip = [c for c in parts[side] if c['origin'][2] == -40]
                assert tip and min(c['origin'][2] for c in parts[side]) == -40
                # The two octagonal rings are built from segments rotated around each bore.
                assert {c['rotation'][2] for c in tip if c.get('pivot', [])[:2] == [x, 30]} == set(range(45, 360, 45))
            for cls in ('morph/Bastion', 'client/render/BastionArms'):
                assert 'com/skibidicraft/gmanmorph/' + cls + '.class' in jar.namelist()
            translated('tag.gman_morph.bazookas')
        assert data('models/item/' + name + '_spawn_egg.json')['parent'].endswith('template_spawn_egg')
        translated('entity.gman_morph.' + name)
        translated('item.gman_morph.' + name + '_spawn_egg')
    for name in ('infected_titan_tv', 'canyon_reaper', 'astro_obliterator', 'astro_bastion'):
        translated('char.gman_morph.' + name)
        for i in range(4):
            translated(f'skill.gman_morph.{name}.{i}')
    assert not any('/dev/PalacePlaytest' in name for name in jar.namelist())
    for cls in ('item/RoyalCrown', 'portal/PalaceBattle', 'portal/PalaceControls', 'portal/PalaceBuilder',
                'portal/PalaceWings', 'portal/PalaceLab', 'block/BanquetBlock', 'item/PalaceTreat'):
        assert 'com/skibidicraft/gmanmorph/' + cls + '.class' in jar.namelist()
    crown = data('models/item/royal_crown.json')
    assert crown['display']['head'] and crown['elements']
    for cube in crown['elements']:
        for face in cube['faces'].values():
            assert face['texture'][1:] in crown['textures']
    translated('item.gman_morph.royal_crown')
    controls = ('skibidi', 'camera', 'astro', 'attack', 'clear', 'crown', 'speed', 'lift',
                'bedroom', 'barracks', 'laboratory', 'throne', 'scientist')
    for action in controls + ('use',):
        translated('palace.gman_morph.sign.' + action)
    for title in controls + ('treasury', 'workshop', 'bunks', 'red_factory', 'blue_factory', 'banquet'):
        translated('palace.gman_morph.label.' + title)
    for msg in ('mixing', 'sample', 'experiment', 'blocked', 'served', 'table_full'):
        translated('palace.gman_morph.' + msg)
    for block in ('banquet', 'palace_table'):
        translated('block.gman_morph.' + block)
    table = data('blockstates/palace_table.json')['variants']['']['model']
    assert table == 'gman_morph:block/palace_table' and data('models/block/palace_table.json')['elements']
    settings = data('blockstates/banquet.json')['variants']
    for dish in ('pizza', 'burger', 'rolls', 'cola', 'lemonade', 'juice'):
        translated('item.gman_morph.' + dish)
        name = 'gman_morph:block/' + dish
        assert settings['dish=' + dish]['model'] == data('models/item/' + dish + '.json')['parent'] == name
        model = data('models/block/' + dish + '.json')
        assert model['elements']
        for cube in model['elements']:
            assert all(0 <= a < b <= 16 for a, b in zip(cube['from'], cube['to'])), dish
            for face in cube['faces'].values():
                assert face['texture'][1:] in model['textures']
    for key in {k for lang in labels for k in lang if k.startswith('palace.gman_morph.')}:
        translated(key)
        assert labels[0][key].count('%s') == labels[1][key].count('%s'), key
    for name in ('canyon', 'sky', 'crater', 'valley', 'palace'):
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
    print('Expedition, palace, crown, Obliterator, Bastion, battle lineup and figures OK')
