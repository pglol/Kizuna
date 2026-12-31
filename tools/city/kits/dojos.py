"""The town's other four dojos: a name board each."""
for _n, _t, _bg, _ink, _edge in (('kurogane', '黒金道場', '2f3238', 'e8e4da', 'a5402f'), ('shirasagi', '白鷺館', 'e9e2d2', '2c2f3a', '6f7f8f'), ('tengu', '天狗坂道場', '7a2f28', 'ffe9b0', 'c9973f'), ('chikurin', '竹林庵', '6f6243', 'f1ead2', '4d6b45')):
    im, d = tex(f'dojo_name_{_n}', 160, 48, rgb(_bg)); d.rectangle((0, 0, 159, 47), None, rgb(_edge), 3); words(d, _t, (10, 6, 150, 42), rgb(_ink))
    prop(f'dojo_name_{_n}', 'Dojo Name Board', [el(-14, 1, 13, 30, 14, 15, 'c:brown', north=f'dojo_name_{_n}'), el(-10, 6, 15, 26, 9, 16, 'c:brown')], box=(0, 1, 13, 16, 14, 16))
