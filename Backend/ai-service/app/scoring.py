"""
Le coeur "IA" : calcul du score de compatibilite, sans appel reseau (facile a tester).

score = 70 % x couverture des competences  +  30 % x similarite des textes (TF-IDF + cosinus)

- Couverture : part des competences demandees par l'offre que le CV possede.
- TF-IDF + cosinus (NLP, meme formule que TfidfVectorizer de scikit-learn, ecrite en Python pur) : compare le texte du CV (resume, experience, formation)
  a la description de l'offre, meme si les mots ne sont pas dans la liste des competences.
Le score est explicable : on renvoie les competences trouvees et manquantes.
"""
import math
import re
from collections import Counter

_TOKEN = re.compile(r"(?u)\b\w\w+\b")  # meme decoupage que scikit-learn

SKILL_WEIGHT = 0.7
TEXT_WEIGHT = 0.3
LEVELS = {"BEGINNER": 1, "INTERMEDIATE": 2, "ADVANCED": 3, "EXPERT": 4}


def _norm(s):
    return (s or "").strip().lower()


def cv_text(cv):
    parts = [cv.get("title"), cv.get("summary"), cv.get("experience"), cv.get("education")]
    parts += [s.get("skillName") for s in cv.get("skills") or []]
    return " ".join(p for p in parts if p)


def offer_text(offer):
    parts = [offer.get("title"), offer.get("description"), offer.get("domain")]
    parts += offer.get("requiredSkills") or []
    return " ".join(p for p in parts if p)


def text_similarity(a, b):
    """Similarite cosinus entre deux textes representes en TF-IDF (0 a 1)."""
    if not a.strip() or not b.strip():
        return 0.0
    docs = [Counter(_TOKEN.findall(a.lower())), Counter(_TOKEN.findall(b.lower()))]
    if not docs[0] or not docs[1]:
        return 0.0
    n = len(docs)
    df = Counter(term for d in docs for term in d)
    idf = {t: math.log((1 + n) / (1 + df[t])) + 1 for t in df}  # idf lisse
    vecs = []
    for d in docs:
        v = {t: c * idf[t] for t, c in d.items()}
        norm = math.sqrt(sum(x * x for x in v.values()))
        vecs.append({t: x / norm for t, x in v.items()})
    return float(sum(x * vecs[1].get(t, 0.0) for t, x in vecs[0].items()))


def extract_skills(cv, known_skills):
    """Competences du CV + competences connues trouvees dans le texte libre du CV."""
    skills = {s.get("skillName") for s in cv.get("skills") or [] if s.get("skillName")}
    text = _norm(" ".join(filter(None, [cv.get("summary"), cv.get("experience"), cv.get("education")])))
    for k in known_skills:
        if _norm(k) and _norm(k) in text:
            skills.add(k)
    return sorted(skills, key=str.lower)


def experience_level(cv):
    """Niveau moyen des competences du CV : JUNIOR / INTERMEDIAIRE / SENIOR."""
    levels = [LEVELS.get(s.get("level"), 1) for s in cv.get("skills") or []]
    avg = sum(levels) / len(levels) if levels else 1
    if avg >= 3:
        return "SENIOR"
    if avg >= 2:
        return "INTERMEDIAIRE"
    return "JUNIOR"


def compute_compatibility(cv, offer, cv_skills=None):
    """Score 0-100 + competences trouvees / manquantes + phrase d'explication."""
    owned = {_norm(s) for s in (cv_skills if cv_skills is not None
                                else [s.get("skillName") for s in cv.get("skills") or []])}
    required = offer.get("requiredSkills") or []
    matched = [s for s in required if _norm(s) in owned]
    missing = [s for s in required if _norm(s) not in owned]

    coverage = len(matched) / len(required) if required else 0.0
    similarity = text_similarity(cv_text(cv), offer_text(offer))
    score = round(100 * (SKILL_WEIGHT * coverage + TEXT_WEIGHT * similarity), 1)

    reason = f"{len(matched)}/{len(required)} competences demandees"
    if matched:
        reason += " (" + ", ".join(matched) + ")"
    if missing:
        reason += " ; manquantes : " + ", ".join(missing)
    reason += f" ; similarite du profil : {round(similarity * 100)} %"

    return {"score": score, "matchedSkills": matched, "missingSkills": missing,
            "textSimilarity": round(similarity, 3), "reason": reason}
