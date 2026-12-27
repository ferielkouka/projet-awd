"""Entites du service (diagramme de classes : Recommendation et CVAnalysis)."""
from sqlalchemy import Column, Float, Integer, String

from app.database import Base


class Recommendation(Base):
    """Une offre recommandee a un etudiant, avec son score et la raison (score explicable)."""
    __tablename__ = "recommendation"
    id = Column(Integer, primary_key=True)
    student_id = Column(String(64), index=True)   # id Keycloak (UUID)
    offer_id = Column(Integer)
    compatibility_score = Column(Float)
    reason = Column(String(500))


class CVAnalysis(Base):
    """Resultat de l'analyse d'un CV : competences extraites + niveau d'experience."""
    __tablename__ = "cv_analysis"
    id = Column(Integer, primary_key=True)
    cv_id = Column(Integer, unique=True)
    extracted_skills = Column(String(1000))   # "Java,Docker,SQL"
    experience_level = Column(String(20))     # JUNIOR / INTERMEDIAIRE / SENIOR
