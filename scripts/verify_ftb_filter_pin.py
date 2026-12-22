"""Shared exact FTB Filter System source-pin guard; runtime behavior is separate."""
import tomllib

# Verified exact official JAR in provider refresh audit 47471300989.
FILENAME = "ftb-filter-system-neoforge-21.1.5.jar"
SHA512 = "09365e6505b02c314f5239dc62af427eb85f01cedf44e4977d45b72ac68a067015d0eff4e032aeb1873a9b8abdd78218be36135e20071ed21b48533d042eef4e"
PROJECT = 943925
FILE = 9698388

def validate_ftb_filter_pin(text):
    pin = tomllib.loads(text)
    lock = pin.get("download", {})
    identity = pin.get("update", {}).get("curseforge", {})
    if (pin.get("filename") != FILENAME or pin.get("side") != "both"
            or lock.get("hash-format") != "sha512" or lock.get("hash") != SHA512
            or identity.get("project-id") != PROJECT or identity.get("file-id") != FILE):
        raise ValueError("Unreviewed FTB Filter System pin; reverify exact native release")
