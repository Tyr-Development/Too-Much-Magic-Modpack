"""Exact TMM repository ownership and authorized human are separate identities.

Mirrors the accepted module event/REST association distinction, but binds one
immutable repository ID and two exact owner/slug pairs, not all Tyr repos.
"""
HUMAN_LOGIN = "heatwaveqc"
HUMAN_ID = 22598785
ORG_LOGIN = "Tyr-Development"
ORG_ID = 365746652
REPOSITORY_ID = 1457296889
PERSONAL_REPO = "heatwaveqc/Too-Much-Magic-Modpack"
ORG_REPO = "Tyr-Development/Too-Much-Magic-Modpack"

OWNERS = {
    PERSONAL_REPO: (HUMAN_LOGIN, HUMAN_ID, "User"),
    ORG_REPO: (ORG_LOGIN, ORG_ID, "Organization"),
}


def owner_tuple(repo):
    if not isinstance(repo, str) or repo not in OWNERS:
        raise ValueError("Not the exact TMM repository")
    return OWNERS[repo]


def matches_identity(user, expected):
    return (isinstance(user, dict) and type(user.get("id")) is int
            and (user.get("login"), user.get("id"), user.get("type")) == expected)


def human(user):
    return matches_identity(user, (HUMAN_LOGIN, HUMAN_ID, "User"))


def repository_matches(repository):
    if not isinstance(repository, dict):
        return False
    repo = repository.get("full_name")
    return (isinstance(repo, str) and repo in OWNERS
            and type(repository.get("id")) is int
            and repository["id"] == REPOSITORY_ID
            and matches_identity(repository.get("owner"), OWNERS[repo]))


def repository_name(repository):
    if not repository_matches(repository):
        raise ValueError("Untrusted TMM repository identity")
    return repository["full_name"]


def environment_repository(env):
    repo = env.get("GITHUB_REPOSITORY")
    login, owner_id, _ = owner_tuple(repo)
    if (env.get("GITHUB_REPOSITORY_ID") != str(REPOSITORY_ID)
            or env.get("GITHUB_REPOSITORY_OWNER") != login
            or env.get("GITHUB_REPOSITORY_OWNER_ID") != str(owner_id)):
        raise ValueError("TMM runner repository identity mismatch")
    return repo


def command_repository(event, env):
    repo = environment_repository(env)
    if (repository_name(event.get("repository")) != repo
            or env.get("GITHUB_EVENT_NAME") != "issue_comment"
            or env.get("GITHUB_REF") != "refs/heads/main"):
        raise ValueError("TMM command event/context mismatch")
    return repo


def authorized_comment(repo, comment):
    owner_tuple(repo)
    allowed = ("OWNER",) if repo == PERSONAL_REPO else ("OWNER", "MEMBER")
    return comment.get("author_association") in allowed and human(comment.get("user"))


def corroborated_comment(repo, comment):
    owner_tuple(repo)
    # Private organization membership can appear as COLLABORATOR in REST.
    # This corroborates the already-authorized exact human event only.
    allowed = ("OWNER",) if repo == PERSONAL_REPO else ("OWNER", "MEMBER", "COLLABORATOR")
    return comment.get("author_association") in allowed and human(comment.get("user"))


def api_root(repo):
    owner_tuple(repo)
    return "https://api.github.com/repos/" + repo
