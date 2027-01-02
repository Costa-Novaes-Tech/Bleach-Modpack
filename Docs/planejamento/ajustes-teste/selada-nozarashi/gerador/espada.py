import sys; sys.path.insert(0, sys.path[0]); from artes import *
O = '/tmp/claude-0/s/306187717434/scratchpad/selada-nozarashi/' + (sys.argv[1] if len(sys.argv) > 1 else 't') + '/'; S = Stage(); FX(np.zeros(3)).build(S.fx)
for E in S.E: show(E, False)
def only(*ks):
    show(S.P, False)
    for o in S.old.children: o.hide_render = True
    for k in ks:
        for o in (S.old.children if k == 'old' else S.P[k].children): o.hide_render = False
def stand(ob, x, z=.42): ob.matrix_world = Matrix.Translation((x, 0, z + .45)) @ Matrix.Rotation(-.28, 4, 'Y') @ Matrix.Rotation(-math.pi / 2, 4, 'Z') @ Matrix.Rotation(math.pi / 2, 4, 'Z')
look(S.cam, (0, -4.4, 1.5), (.0, 0, 1.60), 38); only('old'); stand(S.old, -.15); S.old.matrix_world = S.old.matrix_world @ Matrix.Scale(1.15 / .92, 4); render(O + 'esp_hoje.png', 760, 460, 20); only('katana', 'sheath'); stand(S.P['katana'], -.35); S.P['sheath'].matrix_world = Matrix.Translation((.45, 0, .62)) @ Matrix.Rotation(-.28, 4, 'Y') @ Matrix.Rotation(math.pi, 4, 'Z') @ Matrix.Rotation(math.pi, 4, 'Z'); render(O + 'esp_nova.png', 760, 460, 20)
# carried at the waist, today and proposed: nothing in the hand
look(S.cam, (-2.7, 1.6, 1.75), (0, -.12, .92), 44); q = dict(REST, armR=(.14, .04, -1), armL=(-.14, .02, -1))
pose(S.P, dict(q, patch=False)); tor = Matrix.Translation((0, 0, 12 * PX - .01))
for o in S.P['katana'].children: o.hide_render = True
for o in S.P['sheath'].children: o.hide_render = True
for o in S.old.children: o.hide_render = False
S.old.matrix_world = tor @ Matrix.Translation((-5.2 * PX, 1. * PX, 1.6 * PX)) @ frame((-.24, -.62, -.74), (0, .7, -.5)) @ Matrix.Scale(.7 / .92, 4); render(O + 'cin_hoje.png', 760, 460, 20)
pose(S.P, q); S.P['katana'].matrix_world = S.P['sheath'].matrix_world @ Matrix.Translation((0, 0, -6.2 * PX * SC)); 
for o in S.old.children: o.hide_render = True
for o in S.P['katana'].children: o.hide_render = int(o.name.split('k')[-1]) > 11
render(O + 'cin_nova.png', 760, 460, 20); print('T ok')
