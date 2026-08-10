"""OMERTA ROOTFORGE BACKEND — content.py

Guides and mods catalogs. Server-driven and editable via these endpoints
without requiring an app rebuild — the opposite of the original app, which
compiled this content permanently into the APK.
"""
from fastapi import APIRouter, Depends

from app import storage
from app.auth import require_token
from app.models import GuideItem, ModItem

router = APIRouter(prefix="/api", tags=["content"], dependencies=[Depends(require_token)])


@router.get("/guides", response_model=list[GuideItem])
async def list_guides(category: str | None = None):
    guides = storage.load_guides()
    if category:
        guides = [g for g in guides if g.category == category]
    return guides


@router.get("/guides/{guide_id}", response_model=GuideItem)
async def get_guide(guide_id: str):
    for g in storage.load_guides():
        if g.id == guide_id:
            return g
    raise ValueError("guide not found")


@router.put("/guides/{guide_id}", response_model=GuideItem)
async def upsert_guide(guide_id: str, guide: GuideItem):
    guides = storage.load_guides()
    guides = [g for g in guides if g.id != guide_id]
    guides.append(guide)
    storage.save_guides(guides)
    return guide


@router.delete("/guides/{guide_id}")
async def delete_guide(guide_id: str):
    guides = storage.load_guides()
    guides = [g for g in guides if g.id != guide_id]
    storage.save_guides(guides)
    return {"deleted": guide_id}


@router.get("/mods", response_model=list[ModItem])
async def list_mods(category: str | None = None):
    mods = storage.load_mods()
    if category:
        mods = [m for m in mods if m.category == category]
    return mods


@router.put("/mods/{mod_id}", response_model=ModItem)
async def upsert_mod(mod_id: str, mod: ModItem):
    mods = storage.load_mods()
    mods = [m for m in mods if m.id != mod_id]
    mods.append(mod)
    storage.save_mods(mods)
    return mod


@router.delete("/mods/{mod_id}")
async def delete_mod(mod_id: str):
    mods = storage.load_mods()
    mods = [m for m in mods if m.id != mod_id]
    storage.save_mods(mods)
    return {"deleted": mod_id}
