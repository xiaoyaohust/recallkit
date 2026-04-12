#!/usr/bin/env python3
"""Validate RecallKit shared-content without external dependencies."""

from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path
from typing import Any


def load_json(path: Path) -> dict[str, Any]:
    try:
        with path.open("r", encoding="utf-8") as handle:
            value = json.load(handle)
    except json.JSONDecodeError as error:
        raise ValueError(f"{path}: invalid JSON: {error}") from error
    except OSError as error:
        raise ValueError(f"{path}: could not read file: {error}") from error

    if not isinstance(value, dict):
        raise ValueError(f"{path}: expected a JSON object")

    return value


def require_string(value: dict[str, Any], key: str, path: Path) -> str:
    raw_value = value.get(key)
    if not isinstance(raw_value, str) or not raw_value.strip():
        raise ValueError(f"{path}: `{key}` must be a non-empty string")
    return raw_value


def validate_deck(shared_content_dir: Path, deck_entry: dict[str, Any]) -> list[str]:
    errors: list[str] = []
    catalog_id = deck_entry.get("id")
    deck_path_value = deck_entry.get("path")

    if not isinstance(catalog_id, str) or not catalog_id.strip():
        return ["catalog entry is missing a non-empty `id`"]
    if not isinstance(deck_path_value, str) or not deck_path_value.strip():
        return [f"{catalog_id}: catalog entry is missing a non-empty `path`"]

    deck_dir = shared_content_dir / deck_path_value
    deck_json_path = deck_dir / "deck.json"
    cards_json_path = deck_dir / "cards.json"

    if not deck_dir.is_dir():
        return [f"{catalog_id}: deck path does not exist: {deck_dir}"]
    if not deck_json_path.is_file():
        errors.append(f"{catalog_id}: missing deck.json")
    if not cards_json_path.is_file():
        errors.append(f"{catalog_id}: missing cards.json")
    if errors:
        return errors

    try:
        deck = load_json(deck_json_path)
        cards_document = load_json(cards_json_path)
    except ValueError as error:
        return [str(error)]

    try:
        deck_id = require_string(deck, "id", deck_json_path)
    except ValueError as error:
        return [str(error)]
    if deck_id != catalog_id:
        errors.append(f"{deck_json_path}: deck id `{deck_id}` does not match catalog id `{catalog_id}`")

    cards_deck_id = cards_document.get("deckId")
    if cards_deck_id != deck_id:
        errors.append(f"{cards_json_path}: deckId `{cards_deck_id}` does not match deck id `{deck_id}`")

    cards = cards_document.get("cards")
    if not isinstance(cards, list):
        errors.append(f"{cards_json_path}: `cards` must be an array")
        return errors

    expected_count = deck.get("cardCount")
    if expected_count != len(cards):
        errors.append(f"{deck_json_path}: cardCount {expected_count} does not match cards length {len(cards)}")
    if deck_entry.get("cardCount") != expected_count:
        errors.append(
            f"{catalog_id}: catalog cardCount {deck_entry.get('cardCount')} does not match deck cardCount {expected_count}"
        )

    seen_card_ids: set[str] = set()
    for index, card in enumerate(cards, start=1):
        if not isinstance(card, dict):
            errors.append(f"{cards_json_path}: card #{index} must be an object")
            continue

        card_id = card.get("id")
        if not isinstance(card_id, str) or not card_id.strip():
            errors.append(f"{cards_json_path}: card #{index} has an empty id")
        elif card_id in seen_card_ids:
            errors.append(f"{cards_json_path}: duplicate card id `{card_id}`")
        else:
            seen_card_ids.add(card_id)

        if card.get("deckId") != deck_id:
            errors.append(f"{cards_json_path}: card `{card_id or index}` deckId does not match `{deck_id}`")

        for field_name in ("front", "back"):
            value = card.get(field_name)
            if not isinstance(value, str) or not value.strip():
                errors.append(f"{cards_json_path}: card `{card_id or index}` has an empty `{field_name}`")

    return errors


def validate(shared_content_dir: Path) -> list[str]:
    catalog_path = shared_content_dir / "catalog" / "deck-catalog.json"
    errors: list[str] = []

    try:
        catalog = load_json(catalog_path)
    except ValueError as error:
        return [str(error)]

    decks = catalog.get("decks")
    if not isinstance(decks, list) or not decks:
        return [f"{catalog_path}: `decks` must be a non-empty array"]

    seen_deck_ids: set[str] = set()
    for deck_entry in decks:
        if not isinstance(deck_entry, dict):
            errors.append(f"{catalog_path}: deck entry must be an object")
            continue

        deck_id = deck_entry.get("id")
        if isinstance(deck_id, str):
            if deck_id in seen_deck_ids:
                errors.append(f"{catalog_path}: duplicate deck id `{deck_id}`")
            seen_deck_ids.add(deck_id)

        errors.extend(validate_deck(shared_content_dir, deck_entry))

    errors.extend(validate_brand_profiles(shared_content_dir))

    return errors


def validate_brand_profiles(shared_content_dir: Path) -> list[str]:
    brands_dir = shared_content_dir / "metadata" / "brands"
    errors: list[str] = []

    if not brands_dir.is_dir():
        return [f"{brands_dir}: expected brand profiles directory"]

    required_profiles = {"starter", "driving", "toefl", "securities"}
    profile_paths = sorted(brands_dir.glob("*.json"))
    profile_ids: set[str] = set()

    for profile_path in profile_paths:
        try:
            profile = load_json(profile_path)
            profile_id = require_string(profile, "id", profile_path)
            app_name = require_string(profile, "appName", profile_path)
            require_string(profile, "tagline", profile_path)
            require_string(profile, "vertical", profile_path)
            require_string(profile, "bundleIdSuffix", profile_path)
        except ValueError as error:
            errors.append(str(error))
            continue

        profile_ids.add(profile_id)
        if not app_name.startswith("RecallKit"):
            errors.append(f"{profile_path}: appName should start with `RecallKit`")

        for color_key in ("primaryColor", "backgroundColor", "surfaceColor"):
            color = profile.get(color_key)
            if not isinstance(color, str) or len(color) != 7 or not color.startswith("#"):
                errors.append(f"{profile_path}: `{color_key}` must be a #RRGGBB string")

    missing_profiles = required_profiles - profile_ids
    if missing_profiles:
        errors.append(f"{brands_dir}: missing brand profiles: {', '.join(sorted(missing_profiles))}")

    return errors


def main() -> int:
    parser = argparse.ArgumentParser(description="Validate RecallKit shared-content.")
    parser.add_argument(
        "--shared-content",
        default=Path(__file__).resolve().parents[1] / "shared-content",
        type=Path,
        help="Path to the shared-content directory.",
    )
    args = parser.parse_args()

    errors = validate(args.shared_content)
    if errors:
        print("Shared content validation failed:", file=sys.stderr)
        for error in errors:
            print(f"- {error}", file=sys.stderr)
        return 1

    print(f"Shared content validation passed: {args.shared_content}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
