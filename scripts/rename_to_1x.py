#!/usr/bin/env python3
"""Run once over the copy of the 26.x code that became version-1: the renames that are the same on every file."""
import pathlib
import re

ROOT = pathlib.Path(__file__).resolve().parent.parent
PKG = 'com.itmecasey.heirloompastures'
for path in (ROOT / 'version-1/src').rglob('*.java'):
    s = path.read_text(encoding='utf-8')
    s = s.replace('import net.minecraft.resources.Identifier;', 'import net.minecraft.resources.ResourceLocation;')
    s = re.sub(r'\bIdentifier\b', 'ResourceLocation', s).replace('.identifier()', '.location()')
    s = s.replace('import net.minecraft.world.item.ItemStackTemplate;', f'import {PKG}.ItemStackTemplate;')
    s = s.replace('net.minecraft.world.level.storage.Value', f'{PKG}.version.Value')
    s = s.replace('.noCollision()', '.noCollission()')
    path.write_text(s, encoding='utf-8', newline='\n')
