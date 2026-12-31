# Things from an ordinary street that do something to whoever runs on them (Play.java says what). Any place may use these; the look and the doing belong to this file and to Play.
im, d = tex('play_stripe', bg=rgb('e9e2d2')); [d.rectangle((x, 0, x + 7, 31), rgb('c9574b')) for x in (0, 16)]; [d.line((x, 0, x, 31), rgb('b8b0a4')) for x in (8, 24)]
im, d = tex('play_canvas', bg=rgb('4a6fa0')); d.rectangle((2, 2, 29, 29), outline=rgb('e9e2d2')); d.line((2, 16, 29, 16), rgb('3c5c88'))
im, d = tex('play_belt_top', bg=rgb('3a3d4a')); [d.line((0, y, 31, y), rgb('565b6c')) for y in range(0, 32, 4)]; [d.polygon([(16, y), (24, y + 6), (20, y + 6), (16, y + 3), (12, y + 6), (8, y + 6)], rgb('e8c14c')) for y in (4, 20)]
im, d = tex('play_grille', bg=rgb('2c2f3c')); [d.ellipse((r, r, 31 - r, 31 - r), outline=rgb('9aa3b5')) for r in (1, 5, 9, 13)]; d.line((0, 16, 31, 16), rgb('9aa3b5')); d.line((16, 0, 16, 31), rgb('9aa3b5'))
prop('play_awning', 'Springy Awning', [el(0, 8, 0, 16, 10, 16, 'play_stripe'), el(0, 4, -.5, 16, 9, 0, 'play_stripe'), el(1, 0, 7.4, 2, 8, 8.4, 'c:grey'), el(14, 0, 7.4, 15, 8, 8.4, 'c:grey')], box=(0, 8, 0, 16, 10, 16))         # throws you up
prop('play_mat', 'Crash Mat', [el(0, 0, 0, 16, 9, 16, 'play_canvas')], box=(0, 0, 0, 16, 9, 16))                                                                                                                                # any fall is soft on it, with a small bounce
prop('play_fan', 'Roof Fan', [el(0, 0, 0, 16, 11, 16, 'c:grey', up='play_grille'), el(-.2, 9, -.2, 16.2, 11.4, 16.2, 'c:dark', up='play_grille')], box=(0, 0, 0, 16, 11, 16))                                                      # blows whoever's over it up
prop('play_belt', 'Conveyor', [el(0, 5, 0, 16, 8, 16, 'c:dark', up='play_belt_top'), el(0, 4, 0, 1, 10, 16, 'c:grey'), el(15, 4, 0, 16, 10, 16, 'c:grey'), el(2, 0, 7, 4, 5, 9, 'c:grey'), el(12, 0, 7, 14, 5, 9, 'c:grey')], box=(0, 0, 0, 16, 8, 16)) # carries you the way it faces
prop('play_loose', 'Loose Boards', [el(0, 13, 0, 5, 15, 16, 'wood_amber'), el(5.6, 13.4, .5, 10.4, 15.4, 15.5, 'wood_amber'), el(11, 13, 0, 16, 15, 16, 'wood_amber')], box=(0, 13, 0, 16, 15, 16))                                  # gives way a moment after it's stepped on, and comes back
prop('play_drawer', 'Sliding Ledge', [el(0, 10, 0, 16, 16, 16, 'c:grey', north='shutter')], box=(0, 10, 0, 16, 16, 16))                                                                                                            # slides out of the wall behind it and back in, over and over
prop('play_zip', 'Pulley', [el(6, 4, 0, 10, 12, 16, 'c:dark'), el(4, 6, 5, 12, 14, 11, 'c:yellow'), el(7.4, 0, 7.4, 8.6, 6, 8.6, 'c:grey')], box=(4, 0, 0, 12, 14, 16))                                                             # hold on, and ride the cable to the next pulley it faces (within 48, lower or level)
prop('play_spin', 'Revolving Sign', [el(7, 0, 7, 9, 16, 9, 'c:grey'), el(-8, 3, 7.2, 24, 13, 8.8, 'play_stripe')], box=(5, 0, 5, 11, 16, 11))                                                                                       # turns; caught, it slings you off the way it's going
prop('play_slick', 'Polished Rail', [el(5, 6, 0, 11, 8, 16, 'c:grey'), el(7, 0, 7, 9, 6, 9, 'c:dark')], box=(5, 0, 0, 11, 8, 16))                                                                                                  # slid along standing up
prop('play_tip', 'Tipping Plank', [el(3, 6, -14, 13, 8, 30, 'wood_amber'), el(5, 0, 6, 11, 6, 10, 'c:dark')], box=(3, 0, 0, 13, 8, 16))                                                                                             # a seesaw: land on one end, whoever's on the other goes up
strung('line_chain', 'Steel Chain', [el(6.8, 0, 7.4, 9.2, 7, 8.6, 'c:grey'), el(7.4, 8, 6.8, 8.6, 15, 9.2, 'c:grey')])
strung('line_rope', 'Thick Rope', [el(7, 0, 7, 9, 16, 9, 'wood_amber')])
strung('line_cable', 'Black Cable', [el(7.4, 0, 7.4, 8.6, 16, 8.6, 'c:ink')])
strung('line_vine', 'Vine', [el(7, 0, 7, 9, 16, 9, 'bark'), el(4, 3, 7.6, 8, 7, 8.4, 'leaf_deep'), el(8, 10, 7.6, 12, 14, 8.4, 'leaf_deep')])
strung('bar_steel', 'Scaffold Tube', [el(7, 0, 7, 9, 16, 9, 'c:grey')], True)
strung('bar_bamboo', 'Bamboo Pole', [el(7, 0, 7, 9, 15, 9, 'c:green'), el(6.8, 15, 6.8, 9.2, 16, 9.2, 'c:yellow')], True)
strung('bar_red', 'Red Rail', [el(7, 0, 7, 9, 16, 9, 'c:red')], True)
