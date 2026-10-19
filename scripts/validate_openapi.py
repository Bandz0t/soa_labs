#!/usr/bin/env python3
"""Validate the Lab 1 OpenAPI contract and every embedded/local XML example."""
from __future__ import annotations

import argparse
from copy import deepcopy
import math
from pathlib import Path
import sys
import warnings
import xml.etree.ElementTree as ET

import yaml
from openapi_spec_validator import validate
from openapi_schema_validator import OAS30ReadValidator, OAS30WriteValidator

# OAS 3.0 uses local JSON pointers rooted in the entire OpenAPI document.
# jsonschema<5 retains this resolver; dependencies are pinned in requirements-validation.txt.
with warnings.catch_warnings():
    warnings.simplefilter('ignore', DeprecationWarning)
    from jsonschema import RefResolver


METHODS = {'get', 'post', 'put', 'delete', 'patch', 'head', 'options', 'trace'}
EXPECTED = {
    ('/bands', 'get'), ('/bands', 'post'),
    ('/bands/{id}', 'get'), ('/bands/{id}', 'put'), ('/bands/{id}', 'delete'),
    ('/bands/frontmen/unique', 'get'), ('/bands/participants/sum', 'get'),
    ('/bands/search/by-name-prefix', 'get'),
    ('/grammy/band/{band-id}/participants/remove', 'post'),
    ('/grammy/band/{band-id}/reward/{genre}', 'post'),
}


class Contract:
    def __init__(self, spec):
        self.spec = spec
        self.xml_count = 0

    def dereference(self, schema):
        if '$ref' not in schema:
            return schema
        ref = schema['$ref']
        if not ref.startswith('#/'):
            raise ValueError(f'Only local references are supported: {ref}')
        value = self.spec
        for part in ref[2:].split('/'):
            value = value[part.replace('~1', '/').replace('~0', '~')]
        return self.dereference(value)

    def expanded(self, schema):
        result = deepcopy(self.dereference(schema))
        for part in result.pop('allOf', []):
            child = self.expanded(part)
            result.setdefault('properties', {}).update(child.get('properties', {}))
            if 'type' not in result and 'type' in child:
                result['type'] = child['type']
            if 'xml' not in result and 'xml' in child:
                result['xml'] = child['xml']
        if 'anyOf' in result:
            choices = result.pop('anyOf')
            # Nullable alternatives have no XML element: omission represents null.
            choice = next(c for c in choices if c.get('enum') != [None])
            child = self.expanded(choice)
            child.update(result)
            result = child
        return result

    def from_element(self, node, schema):
        shape = self.expanded(schema)
        kind = shape.get('type')
        if node.attrib:
            raise ValueError(f'Unexpected XML attributes on {node.tag}')
        if kind in {'object', 'array'} and (
                (node.text or '').strip() or any((child.tail or '').strip() for child in node)):
            raise ValueError(f'Unexpected text inside {node.tag}')
        if kind == 'array':
            item_schema = shape['items']
            item_name = self.expanded(item_schema).get('xml', {}).get('name')
            if not item_name:
                raise ValueError(f'Missing XML item name for {node.tag}')
            if any(child.tag != item_name for child in node):
                raise ValueError(f'Unexpected array item inside {node.tag}; expected {item_name}')
            return [self.from_element(child, item_schema) for child in node]
        if kind == 'object':
            properties = shape.get('properties', {})
            names = {self.expanded(prop).get('xml', {}).get('name', key): key
                     for key, prop in properties.items()}
            value = {}
            for child in node:
                if child.tag not in names:
                    raise ValueError(f'Unexpected XML element {child.tag} in {node.tag}')
                key = names[child.tag]
                if key in value:
                    raise ValueError(f'Duplicate XML element {child.tag} in {node.tag}')
                value[key] = self.from_element(child, properties[key])
            return value
        if len(node):
            raise ValueError(f'Unexpected nested XML in scalar {node.tag}')
        text = node.text or ''
        if kind == 'integer':
            return int(text)
        if kind == 'number':
            number = float(text)
            if not math.isfinite(number):
                raise ValueError(f'Non-finite number in {node.tag}')
            return number
        if kind == 'boolean':
            if text not in ['true', 'false']:
                raise ValueError(f'Invalid boolean {text}')
            return text == 'true'
        return text

    def validator(self, schema, write=False):
        cls = OAS30WriteValidator if write else OAS30ReadValidator
        return cls(schema, resolver=RefResolver.from_schema(self.spec),
                   format_checker=cls.FORMAT_CHECKER)

    def check_xml(self, xml, schema, label, write=False, status=None):
        if not isinstance(xml, str):
            raise ValueError(f'{label}: XML example must be a string')
        root = ET.fromstring(xml)
        expected = self.expanded(schema).get('xml', {}).get('name')
        if root.tag != expected:
            raise ValueError(f'{label}: expected XML root {expected}, got {root.tag}')
        value = self.from_element(root, schema)
        self.validator(schema, write).validate(value)
        if status is not None and status >= 400:
            if not isinstance(value, dict) or value.get('code') != status:
                raise ValueError(f'{label}: error code must equal HTTP status {status}')
        self.xml_count += 1

    def check_media(self, media, label, write=False, status=None):
        if set(media) != {'application/xml'}:
            raise ValueError(f'{label}: all bodies must use application/xml')
        item = media['application/xml']
        examples = [item['example']] if 'example' in item else [
            self.dereference(ex)['value'] for ex in item.get('examples', {}).values()]
        if not examples:
            raise ValueError(f'{label}: missing XML examples')
        for index, xml in enumerate(examples):
            self.check_xml(xml, item['schema'], f'{label}[{index}]', write, status)

    def check_constraints(self):
        schemas = self.spec['components']['schemas']
        def check(name, payload, accepted, write=False):
            errors = list(self.validator(schemas[name], write).iter_errors(payload))
            if bool(errors) == accepted:
                raise ValueError(f'{name}: boundary case failed: {payload!r}')
        check('Coordinates', {'x': -619, 'y': 0.0}, True)
        check('Coordinates', {'x': -620, 'y': 0.0}, False)
        minimal = {'name': 'A', 'coordinates': {'x': 0, 'y': 0.0}}
        check('MusicBandInput', minimal, True, True)
        check('MusicBandInput', dict(minimal, numberOfParticipants=None, genre=None, frontMan=None), True, True)
        for extra in [{'name': ''}, {'coordinates': None}, {'numberOfParticipants': 0}, {'genre': 'ROCK'}, {'frontMan': {'name': 'A', 'weight': 0}}]:
            check('MusicBandInput', dict(minimal, **extra), False, True)
        check('Person', {'name': 'A', 'weight': 1, 'location': None}, True)
        check('Person', {'name': 'A', 'weight': 1, 'location': {}}, False)
        check('MusicBand', minimal, False)
        check('UniqueFrontMenResponse', [{'name': 'A', 'weight': 1}] * 2, False)
        check('ParticipantsSumResponse', {'sum': 0}, True)
        check('ParticipantsSumResponse', {'sum': -1}, False)

    def run(self, example_dir):
        validate(self.spec)
        schemas = self.spec['components']['schemas']
        for name, schema in schemas.items():
            xml = schema.get('x-xml-example')
            self.check_xml(xml, schema, f'schema {name}', write=name == 'MusicBandInput')
            file = example_dir / f'{name}.xml'
            if file.read_text(encoding='utf-8').strip() != xml.strip():
                raise ValueError(f'{file}: does not match x-xml-example')
        found = set()
        ids = set()
        for path, path_item in self.spec['paths'].items():
            for method, operation in path_item.items():
                if method not in METHODS:
                    continue
                found.add((path, method))
                op_id = operation.get('operationId')
                if not op_id or op_id in ids:
                    raise ValueError(f'Missing or duplicate operationId: {op_id}')
                ids.add(op_id)
                if 'requestBody' in operation:
                    body = self.dereference(operation['requestBody'])
                    self.check_media(body['content'], f'{method} {path} request', write=True)
                for status, response in operation['responses'].items():
                    response = self.dereference(response)
                    code = int(status)
                    if code == 204:
                        if 'content' in response:
                            raise ValueError('204 response must not have content')
                        continue
                    self.check_media(response.get('content', {}), f'{method} {path} {status}', status=code)
        if not EXPECTED <= found:
            raise ValueError(f'Missing required operations: {EXPECTED - found}')
        for name, response in self.spec['components']['responses'].items():
            self.check_media(self.dereference(response)['content'], f'component response {name}')
        self.check_constraints()
        print(f'PASS: OpenAPI 3.0.3; {len(found)} operations; {len(schemas)} schema XML files; '
              f'{self.xml_count} XML examples; domain boundary cases')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    repo = Path(__file__).resolve().parents[1]
    parser.add_argument('--spec', type=Path, default=repo / 'openapi' / 'openapi.yaml')
    parser.add_argument('--examples', type=Path, default=repo / 'schemas' / 'examples')
    args = parser.parse_args()
    try:
        source = args.spec.read_text(encoding='utf-8')
        canonical = repo / 'openapi' / 'openapi.yaml'
        ui_root = repo / 'swagger-ui'
        if args.spec.resolve() == canonical.resolve() and (ui_root / 'index.html').exists():
            if (ui_root / 'openapi.yaml').read_text(encoding='utf-8') != source:
                raise ValueError('swagger-ui/openapi.yaml differs from canonical openapi/openapi.yaml')
        spec = yaml.safe_load(source)
        Contract(spec).run(args.examples)
    except Exception as error:
        print(f'FAIL: {error}', file=sys.stderr)
        return 1
    return 0


if __name__ == '__main__':
    raise SystemExit(main())
