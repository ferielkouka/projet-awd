"""AIRecommendationService : logique metier (appelle les clients, calcule, enregistre)."""
from sqlalchemy.orm import Session

from app.clients import CVServiceClient, OfferServiceClient, UserServiceClient
from app.models import CVAnalysis, Recommendation
from app.scoring import compute_compatibility, experience_level, extract_skills


class AIRecommendationService:

    def __init__(self, db: Session, token: str | None = None):
        self.db = db
        self.token = token
        self.users = UserServiceClient()
        self.cvs = CVServiceClient()
        self.offers = OfferServiceClient()

    def _known_skills(self, offers=None):
        """Toutes les competences demandees par les offres (vocabulaire pour lire le texte du CV)."""
        offers = offers if offers is not None else self.offers.get_all_offers(self.token)
        return {s for o in offers for s in o.get("requiredSkills") or []}

    # ---------- analyse de CV ----------
    def analyze_cv(self, cv_id: int):
        cv = self.cvs.get_cv(cv_id, self.token)
        known = self._known_skills()
        analysis = self.db.query(CVAnalysis).filter_by(cv_id=cv_id).first() or CVAnalysis(cv_id=cv_id)
        analysis.extracted_skills = ",".join(extract_skills(cv, known))
        analysis.experience_level = experience_level(cv)
        self.db.add(analysis)
        self.db.commit()
        return analysis

    # ---------- matching etudiant / offre ----------
    def compute_compatibility(self, student_id: int, offer_id: int):
        cv = self.cvs.get_cv_of_student(student_id, self.token)
        offer = self.offers.get_offer(offer_id, self.token)
        # Competences du CV = declarees + trouvees dans le texte (resume, experience, formation)
        result = compute_compatibility(cv, offer, extract_skills(cv, self._known_skills()))
        return {"studentId": student_id, "cvId": cv["id"], "offerId": offer_id,
                "offerTitle": offer.get("title"), **result}

    # ---------- recommandations pour un etudiant ----------
    def generate_recommendations(self, student_id: int, top: int = 5):
        """Renvoie les recommandations enregistrees ; sinon les calcule et les enregistre."""
        saved = (self.db.query(Recommendation).filter_by(student_id=student_id)
                 .order_by(Recommendation.compatibility_score.desc()).all())
        if saved:
            return saved

        cv = self.cvs.get_cv_of_student(student_id, self.token)
        profile = self.users.get_student_profile(student_id, self.token)  # optionnel
        all_offers = self.offers.get_all_offers(self.token)
        owned = extract_skills(cv, self._known_skills(all_offers))
        recos = []
        for offer in [o for o in all_offers if o.get("status") in (None, "OPEN", "ACTIVE")]:
            r = compute_compatibility(cv, offer, owned)
            recos.append(Recommendation(student_id=student_id, offer_id=offer["id"],
                                        compatibility_score=r["score"], reason=r["reason"]))
        recos.sort(key=lambda r: r.compatibility_score, reverse=True)
        recos = recos[:top]
        self.db.add_all(recos)
        self.db.commit()
        return recos

    # ---------- meilleurs candidats pour une entreprise ----------
    def company_recommendations(self, company_id: int, top: int = 5):
        offers = self.offers.get_company_offers(company_id, self.token)
        cvs = self.cvs.get_all_cvs(self.token)
        known = self._known_skills()
        result = []
        for offer in offers:
            candidates = []
            for cv in cvs:
                r = compute_compatibility(cv, offer, extract_skills(cv, known))
                candidates.append({"studentId": cv.get("studentId"), "cvId": cv["id"],
                                   "score": r["score"], "reason": r["reason"]})
            candidates.sort(key=lambda c: c["score"], reverse=True)
            result.append({"offerId": offer["id"], "offerTitle": offer.get("title"),
                           "candidates": candidates[:top]})
        return result


def clear_recommendations(db: Session):
    """Appele a la reception d'un evenement offer.published : les recommandations seront recalculees."""
    deleted = db.query(Recommendation).delete()
    db.commit()
    return deleted
