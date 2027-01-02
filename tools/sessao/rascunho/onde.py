"""Where things are, in the cloud or on a Mac. Drafts never live in the repository: BLEACH_RASCUNHO says where."""
import os, sys
REPO = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', '..')) + '/'
T = os.path.join(os.environ.get('BLEACH_RASCUNHO', os.path.expanduser('~/bleach-rascunho')), os.environ.get('TEMA', 'selada-senbonzakura')) + '/'
D = next((d + '/' for d in ('/usr/share/fonts/truetype/dejavu', os.path.expanduser('~/Library/Fonts'), '/Library/Fonts', '/opt/homebrew/share/fonts') if os.path.exists(d + '/DejaVuSans.ttf')), '')
THREADS = int(os.environ.get('FIOS', max(1, (os.cpu_count() or 4) - 2)))

def device(scene):
    """The graphics card of a Mac when there is one and nobody asked for the processor; the cloud only has the processor."""
    import bpy
    scene.cycles.device = 'CPU'; scene.render.threads_mode = 'FIXED'; scene.render.threads = THREADS
    if sys.platform != 'darwin' or os.environ.get('SO_CPU'): return 'CPU'
    try:
        p = bpy.context.preferences.addons['cycles'].preferences; p.compute_device_type = 'METAL'; p.refresh_devices()
        gpu = [d for d in p.devices if d.type == 'METAL']
        for d in p.devices: d.use = d.type == 'METAL'
        if gpu: scene.cycles.device = 'GPU'; return 'METAL'
    except Exception as e: print('no Metal, on the processor:', e)
    return 'CPU'
