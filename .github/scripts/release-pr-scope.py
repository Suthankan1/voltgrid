"""Classify the checked-out PR merge tree against its base."""
import subprocess
import sys
from pathlib import PurePosixPath


def main():
    paths = subprocess.check_output(
        ["git", "diff", "--name-only", "-z", "--no-renames", sys.argv[1], sys.argv[2], "--"]
    ).split(b"\0")[:-1]
    documentation = paths and all(
        path.startswith(b"docs/")
        and PurePosixPath(path.decode(errors="surrogateescape")).suffix in {".md", ".csv"}
        for path in paths
    )
    print("documentation" if documentation else "full")


if __name__ == "__main__":
    main()
