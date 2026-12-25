"""AIController : les endpoints REST /api/ai (documentes automatiquement dans Swagger /docs)."""
from fastapi import APIRouter, Depends
from sqlalchemy.orm import Session

from app.database import get_db
from app.security import require_roles
from app.service import AIRecommendationService

router = APIRouter(prefix="/api/ai", tags=["AI Recommendation"])


@router.get("/recommendations/student/{student_id}",
            summary="Offres recommandees a un etudiant (triees par score)")
def get_recommendations(student_id: int, top: int = 5, db: Session = Depends(get_db),
                        token=Depends(require_roles("ETUDIANT", "ADMIN"))):
    recos = AIRecommendationService(db, token).generate_recommendations(student_id, top)
    return [{"id": r.id, "studentId": r.student_id, "offerId": r.offer_id,
             "compatibilityScore": r.compatibility_score, "reason": r.reason} for r in recos]


@router.get("/match/{student_id}/offer/{offer_id}",
            summary="Score de compatibilite explicable entre un etudiant et une offre")
def match_student_offer(student_id: int, offer_id: int, db: Session = Depends(get_db),
                        token=Depends(require_roles("ETUDIANT", "ENTREPRISE", "ADMIN"))):
    return AIRecommendationService(db, token).compute_compatibility(student_id, offer_id)


@router.get("/recommendations/company/{company_id}",
            summary="Meilleurs candidats pour chaque offre d'une entreprise")
def get_company_recommendations(company_id: int, top: int = 5, db: Session = Depends(get_db),
                                token=Depends(require_roles("ENTREPRISE", "ADMIN"))):
    return AIRecommendationService(db, token).company_recommendations(company_id, top)


@router.get("/cv-analysis/{cv_id}", summary="Analyse d'un CV : competences extraites et niveau")
def analyze_cv(cv_id: int, db: Session = Depends(get_db),
               token=Depends(require_roles("ETUDIANT", "ENTREPRISE", "ADMIN"))):
    a = AIRecommendationService(db, token).analyze_cv(cv_id)
    return {"id": a.id, "cvId": a.cv_id, "extractedSkills": a.extracted_skills.split(",") if a.extracted_skills else [],
            "experienceLevel": a.experience_level}
