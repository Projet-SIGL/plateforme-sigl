#!/usr/bin/env python3
"""Generate the 6 SIGL mock-ups (light scheme) following docs/design/style-guide.md."""
import pathlib

OUT = pathlib.Path(__file__).parent / "html"
OUT.mkdir(exist_ok=True)
FONT = pathlib.Path(__file__).parent / "package" / "files"

CSS = f"""
@font-face{{font-family:Roboto;font-weight:400;src:url('{FONT}/roboto-latin-400-normal.woff2')}}
@font-face{{font-family:Roboto;font-weight:500;src:url('{FONT}/roboto-latin-500-normal.woff2')}}
@font-face{{font-family:Roboto;font-weight:700;src:url('{FONT}/roboto-latin-700-normal.woff2')}}
@font-face{{font-family:Roboto;font-weight:300;src:url('{FONT}/roboto-latin-300-normal.woff2')}}
:root{{
 --primary:#3046A5;--primary-dark:#223380;--primary-light:#5B70CC;
 --secondary:#0B6E66;--success:#1E7B3C;--warning:#9A5B00;--error:#C0282D;--info:#0B6AA8;
 --bg:#F5F6F9;--paper:#FFFFFF;--text:#1A2130;--text2:#525C6E;--disabled:#9BA4B4;
 --divider:#DDE1E9;--ctrl:#7A8496;
}}
*{{box-sizing:border-box}}
body{{margin:0;background:var(--bg);font-family:Roboto,'Liberation Sans',sans-serif;color:var(--text);font-size:14px;width:1280px}}
.appbar{{background:var(--primary);color:#fff;height:56px;display:flex;align-items:center;padding:0 24px;gap:28px}}
.appbar .brand{{font-weight:500;font-size:18px;letter-spacing:.2px}}
.appbar nav{{display:flex;gap:4px;flex:1}}
.appbar nav a{{color:#fff;text-decoration:none;padding:8px 12px;border-radius:8px;font-size:14px;opacity:.85}}
.appbar nav a.on{{background:rgba(255,255,255,.16);opacity:1;font-weight:500}}
.avatar{{display:flex;align-items:center;gap:10px;font-size:13px}}
.avatar .c{{width:32px;height:32px;border-radius:50%;background:#C3CEFF;color:#0E1A4D;display:flex;align-items:center;justify-content:center;font-weight:500}}
.avatar small{{display:block;opacity:.8;font-size:11px}}
main{{padding:20px 24px 24px}}
.crumbs{{color:var(--text2);font-size:13px;margin-bottom:6px}}
.crumbs b{{color:var(--text)}}
h1{{font-size:24px;font-weight:400;margin:0 0 16px}}
.card{{background:var(--paper);border-radius:8px;box-shadow:0 1px 3px rgba(26,33,48,.12),0 1px 2px rgba(26,33,48,.06);padding:16px 18px;margin-bottom:16px;position:relative}}
.card h2{{font-size:16px;font-weight:500;margin:0 0 12px}}
.comp{{position:absolute;top:10px;right:12px;font-family:'DejaVu Sans Mono',monospace;font-size:11px;color:var(--text2);background:#ECEEF3;border-radius:4px;padding:2px 6px}}
.comp.in{{position:static;display:inline-block;margin-left:8px;vertical-align:middle}}
.row{{display:flex;gap:16px;align-items:flex-start}}
.grow{{flex:1}}
.btn{{display:inline-flex;align-items:center;gap:6px;border-radius:8px;padding:7px 14px;font-size:13px;font-weight:500;letter-spacing:.3px;text-transform:uppercase;border:1px solid transparent;white-space:nowrap}}
.btn.c{{background:var(--primary);color:#fff;box-shadow:0 1px 2px rgba(0,0,0,.2)}}
.btn.s{{background:var(--secondary);color:#fff}}
.btn.o{{border-color:var(--primary);color:var(--primary);background:#fff}}
.btn.t{{color:var(--primary);background:transparent;padding:7px 8px}}
.btn.d{{background:#ECEEF3;color:var(--disabled)}}
.field{{border:1px solid var(--ctrl);border-radius:8px;padding:9px 12px;position:relative;background:#fff;font-size:14px;min-height:40px}}
.field label{{position:absolute;top:-8px;left:9px;background:#fff;padding:0 4px;font-size:11px;color:var(--text2)}}
.field.sel::after{{content:'';position:absolute;right:12px;top:16px;border:5px solid transparent;border-top-color:var(--text2)}}
.helper{{font-size:12px;color:var(--text2);margin:4px 2px 0}}
table{{border-collapse:collapse;width:100%;font-size:13px}}
th{{text-align:left;font-weight:500;color:var(--text2);padding:8px 10px;border-bottom:1px solid var(--divider);font-size:12px}}
td{{padding:8px 10px;border-bottom:1px solid var(--divider);vertical-align:middle}}
tr:last-child td{{border-bottom:none}}
.chip{{display:inline-flex;align-items:center;gap:5px;border-radius:16px;padding:3px 10px;font-size:12px;font-weight:500;white-space:nowrap}}
.chip svg{{width:13px;height:13px}}
.st-success{{background:#E3F4E8;color:#14572A}} .st-warning{{background:#FDF0D5;color:#6E4100}}
.st-error{{background:#FCE8E8;color:#8E1B20}} .st-info{{background:#E1F0FA;color:#084C7A}}
.st-neutral{{background:#ECEEF3;color:#3B4454}}
.vis-pub{{background:#44607A;color:#fff}} .vis-res{{background:#6B3FB8;color:#fff}} .vis-conf{{background:#A81B62;color:#fff}}
.vis-pub-s{{background:#E6EDF3;color:#2F4558}} .vis-res-s{{background:#EFE8FA;color:#4B2A86}} .vis-conf-s{{background:#FBE6F0;color:#7A1146}}
.alert{{border-radius:8px;padding:12px 14px;display:flex;gap:10px;font-size:13px;line-height:1.5}}
.alert svg{{flex:none;width:20px;height:20px;margin-top:1px}}
.alert.warning{{background:#FDF0D5;color:#6E4100}} .alert.error{{background:#FCE8E8;color:#8E1B20}}
.alert.info{{background:#E1F0FA;color:#084C7A}} .alert.success{{background:#E3F4E8;color:#14572A}}
.ev{{border-radius:6px;padding:5px 8px 5px 10px;font-size:12px;border-left:4px solid;margin:3px 0;line-height:1.3}}
.ev small{{display:block;opacity:.85;font-size:11px}}
.ev.class{{background:#DCEBFA;color:#0B4F8A;border-color:#1769C2}}
.ev.exam{{background:#FDE5DC;color:#8A2A0B;border-color:#C2410C}}
.ev.company{{background:#E6E9EF;color:#3B4454;border-color:#7A8496}}
.ev.unav{{background:#F3E9DA;color:#5A3E1B;border-color:#8D6B3A}}
.ev.meet{{background:#E4E8F8;color:#223380;border-color:#3046A5}}
.ev.mile{{background:#DDF2EF;color:#084F49;border-color:#0B6E66}}
.dot{{display:inline-block;width:10px;height:10px;border-radius:3px;margin-right:6px;vertical-align:-1px}}
.cb{{display:inline-flex;align-items:center;gap:6px;margin-right:14px;font-size:13px}}
.cb i{{width:16px;height:16px;border-radius:3px;background:var(--primary);display:inline-flex;align-items:center;justify-content:center}}
.cb i.off{{background:#fff;border:2px solid var(--text2)}}
.cb i::after{{content:'';width:8px;height:4px;border-left:2px solid #fff;border-bottom:2px solid #fff;transform:rotate(-45deg) translate(1px,-1px)}}
.cb i.off::after{{display:none}}
.radio{{width:18px;height:18px;border-radius:50%;border:2px solid var(--text2);display:inline-block;vertical-align:middle;position:relative}}
.radio.on{{border-color:var(--primary)}}
.radio.on::after{{content:'';position:absolute;inset:3px;border-radius:50%;background:var(--primary)}}
.gauge{{height:12px;background:#ECEEF3;border-radius:6px;overflow:hidden;display:flex}}
.gauge span{{height:100%}}
.muted{{color:var(--text2)}}
.kpi{{flex:1;background:var(--paper);border-radius:8px;box-shadow:0 1px 3px rgba(26,33,48,.12);padding:14px 16px}}
.kpi .v{{font-size:28px;font-weight:400;margin:2px 0}}
.kpi .l{{font-size:12px;color:var(--text2);text-transform:uppercase;letter-spacing:.4px}}
.tabs{{display:flex;border-bottom:1px solid var(--divider);margin-bottom:16px}}
.tabs div{{padding:10px 18px;font-size:14px;font-weight:500;color:var(--text2);text-transform:uppercase;letter-spacing:.3px}}
.tabs div.on{{color:var(--primary);border-bottom:2px solid var(--primary)}}
.kanban{{display:flex;gap:12px}}
.kanban .col{{flex:1;background:#ECEEF3;border-radius:8px;padding:10px}}
.kanban .col h3{{font-size:12px;font-weight:500;color:var(--text2);margin:0 0 8px;text-transform:uppercase;letter-spacing:.4px}}
.task{{background:#fff;border-radius:6px;padding:8px 10px;margin-bottom:8px;font-size:13px;box-shadow:0 1px 2px rgba(26,33,48,.1)}}
.task small{{display:block;color:var(--text2);font-size:11px;margin-top:2px}}
"""

ICON = {
 "public": '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M12 2a10 10 0 100 20 10 10 0 000-20zm6.9 6h-3a15.6 15.6 0 00-1.4-3.6A8 8 0 0118.9 8zM12 4c.8 1.2 1.5 2.5 1.9 4h-3.8c.4-1.5 1.1-2.8 1.9-4zM4.3 14a8.2 8.2 0 010-4h3.4a16.5 16.5 0 000 4H4.3zm.8 2h3a15.6 15.6 0 001.4 3.6A8 8 0 015.1 16zm3-8h-3a8 8 0 014.3-3.6C8.9 5.5 8.4 6.7 8.1 8zM12 20c-.8-1.2-1.5-2.5-1.9-4h3.8c-.4 1.5-1.1 2.8-1.9 4zm2.3-6H9.7a14.7 14.7 0 010-4h4.6a14.7 14.7 0 010 4zm.3 5.6c.6-1.1 1.1-2.3 1.4-3.6h3a8 8 0 01-4.4 3.6zm1.7-5.6a16.5 16.5 0 000-4h3.4a8.2 8.2 0 010 4h-3.4z"/></svg>',
 "group": '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M16 11a3 3 0 100-6 3 3 0 000 6zm-8 0a3 3 0 100-6 3 3 0 000 6zm0 2c-2.3 0-7 1.2-7 3.5V19h14v-2.5C15 14.2 10.3 13 8 13zm8 0c-.3 0-.6 0-1 .1 1.2.8 2 2 2 3.4V19h6v-2.5c0-2.3-4.7-3.5-7-3.5z"/></svg>',
 "lock": '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M18 8h-1V6a5 5 0 00-10 0v2H6a2 2 0 00-2 2v10a2 2 0 002 2h12a2 2 0 002-2V10a2 2 0 00-2-2zm-6 9a2 2 0 110-4 2 2 0 010 4zm3.1-9H8.9V6a3.1 3.1 0 016.2 0v2z"/></svg>',
 "warn": '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M1 21h22L12 2 1 21zm12-3h-2v-2h2v2zm0-4h-2v-4h2v4z"/></svg>',
 "ok": '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M12 2a10 10 0 100 20 10 10 0 000-20zm-2 15l-5-5 1.4-1.4 3.6 3.6 7.6-7.6L19 8l-9 9z"/></svg>',
 "err": '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M12 2a10 10 0 100 20 10 10 0 000-20zm1 15h-2v-2h2v2zm0-4h-2V7h2v6z"/></svg>',
 "info": '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M12 2a10 10 0 100 20 10 10 0 000-20zm1 15h-2v-6h2v6zm0-8h-2V7h2v2z"/></svg>',
 "clock": '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M12 2a10 10 0 100 20 10 10 0 000-20zm.5 5v5.2l4.5 2.7-.8 1.2L11 13V7h1.5z"/></svg>',
 "send": '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M2 21l21-9L2 3v7l15 2-15 2z"/></svg>',
 "dl": '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M5 20h14v-2H5v2zm14-11h-4V3H9v6H5l7 7 7-7z"/></svg>',
 "add": '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z"/></svg>',
 "search": '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M15.5 14h-.8l-.3-.3A6.5 6.5 0 109.5 16a6.5 6.5 0 004.2-1.6l.3.3v.8l5 5 1.5-1.5-5-5zm-6 0a4.5 4.5 0 110-9 4.5 4.5 0 010 9z"/></svg>',
 "diamond": '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M12 2l10 10-10 10L2 12z"/></svg>',
}
def ic(name, size=16):
    return ICON[name].replace("<svg ", f'<svg width="{size}" height="{size}" ', 1)

VIS = {
 "INTERNAL_PUBLIC": ("vis-pub", "public", "Public interne"),
 "RESTRICTED": ("vis-res", "group", "Restreint"),
 "CONFIDENTIAL": ("vis-conf", "lock", "Confidentiel"),
}
def vis(level, soft=False):
    cls, icn, label = VIS[level]
    return f'<span class="chip {cls}{"-s" if soft else ""}">{ic(icn,13)}{label} <span style="opacity:.75;font-weight:400">({level})</span></span>'

def chip(kind, text, icon=None):
    return f'<span class="chip st-{kind}">{ic(icon,13) if icon else ""}{text}</span>'

def comp(name, inline=False):
    return f'<span class="comp{" in" if inline else ""}">&lt;{name}&gt;</span>'

def appbar(links, active, initials, name, role):
    nav = "".join(f'<a class="{"on" if l==active else ""}">{l}</a>' for l in links)
    return f'''<div class="appbar"><div class="brand">Plate-forme SIGL</div><nav>{nav}</nav>
<div class="avatar"><div class="c">{initials}</div><div>{name}<small>{role}</small></div></div></div>'''

def page(fname, title, body):
    html = f'<!DOCTYPE html><html lang="fr"><head><meta charset="utf-8"><title>{title}</title><style>{CSS}</style></head><body>{body}</body></html>'
    (OUT / fname).write_text(html, encoding="utf-8")

# 1. Mon emploi du temps ------------------------------------------------------
days = ["Lundi 18/01", "Mardi 19/01", "Mercredi 20/01", "Jeudi 21/01", "Vendredi 22/01"]
status = [("exam","Examens (EXAM)")]*5
slots = [
 ("09:00 – 11:00", [("exam","Partiel Architecture SI","ESEO"),("exam","Partiel Génie logiciel","ESEO"),("exam","Partiel Sécurité Cloud","ESEO"),None,None]),
 ("11:00 – 12:30", [("exam","Partiel Architecture SI","suite"),None,("exam","Partiel Microservices","ESEO"),("meet","Réunion Sprint 2","PR01 · salle B12"),None]),
 ("14:00 – 16:00", [("exam","Partiel Réseaux","ESEO"),("exam","Soutenance Anglais","ESEO"),("unav","Indisponibilité : RDV","signalée par l’apprenti"),None,("mile","Jalon : Recette V1","PR01")]),
 ("16:00 – 18:00", [None,None,None,("meet","Point maître d’apprentissage","Thomas Roy"),None]),
]
grid = '<table style="table-layout:fixed"><tr><th style="width:110px">Horaire</th>' + "".join(f"<th>{d}</th>" for d in days) + "</tr>"
grid += '<tr><td class="muted" style="font-size:12px">Statut du jour</td>' + "".join(f'<td><div class="ev {k}" style="margin:0"><b>{t}</b></div></td>' for k,t in status) + "</tr>"
for h, cells in slots:
    grid += f'<tr><td class="muted" style="font-size:12px">{h}</td>'
    for c in cells:
        grid += "<td>" + (f'<div class="ev {c[0]}"><b>{c[1]}</b><small>{c[2]}</small></div>' if c else "") + "</td>"
    grid += "</tr>"
grid += "</table>"
filters = [("#1769C2","Cours (CLASS)"),("#C2410C","Examens (EXAM)"),("#7A8496","Entreprise (COMPANY_PERIOD)"),("#8D6B3A","Indisponibilités (UNAVAILABILITY)"),("#3046A5","Réunions"),("#0B6E66","Jalons")]
fl = "".join(f'<span class="cb"><i></i><span class="dot" style="background:{c}"></span>{t}</span>' for c,t in filters)
page("1-emploi-du-temps.html","Mon emploi du temps", appbar(["Emploi du temps","Mes projets","Mes réunions","Mes évaluations"],"Emploi du temps","CM","Camille Martin","Apprentie (APPRENTICE)") + f'''
<main><div class="crumbs">/emploi-du-temps</div>
<div class="row" style="align-items:center;margin-bottom:14px"><h1 style="margin:0">Mon emploi du temps</h1><span class="muted" style="font-size:15px">Semaine du 18 au 22 janvier 2027</span><div class="grow"></div>
<span class="btn o">‹ Préc.</span><span class="btn o">Aujourd’hui</span><span class="btn o">Suiv. ›</span>
<span class="chip st-neutral" style="padding:6px 12px">Semaine</span><span class="muted">Mois</span></div>
<div class="card" style="padding:32px 18px 12px">{comp("CalendarEventFilter")}<div style="display:flex;flex-wrap:wrap;row-gap:8px;align-items:center"><span class="muted" style="font-size:12px;margin-right:10px">Afficher :</span>{fl}</div></div>
<div class="card" style="padding-top:34px">{comp("WorkStudyCalendar")}{grid}</div>
<div class="row"><div class="alert warning grow">{ic("warn",20)}<div><b>Conflit de calendrier</b> — le jalon « Recette V1 » (PR01) tombe le 22/01 pendant votre semaine d’examens (EXAM 18/01 → 23/01). Votre chef de projet a été averti (R5).</div></div>
<div style="display:flex;flex-direction:column;gap:8px;align-items:flex-end"><span class="btn c">{ic("add",16)}Signaler une indisponibilité</span><span class="comp in" style="margin:0">&lt;UnavailabilityModal&gt;</span></div>
<div style="display:flex;flex-direction:column;gap:8px;align-items:flex-end"><span class="btn o">{ic("dl",16)}Exporter (.ics)</span><span class="comp in" style="margin:0">&lt;ICalExportButton&gt;</span></div></div>
</main>''')

# 2. Page d'un projet ---------------------------------------------------------
page("2-page-projet.html","Page d'un projet", appbar(["Emploi du temps","Projets","Apprentis","Tableau de bord"],"Projets","MD","Marc Dubois","Chef de projet (PROJECT_MANAGER)") + f'''
<main><div class="crumbs">Projets › <b>Refonte de l’intranet (PR01)</b> &nbsp;·&nbsp; /projets/:id</div>
<div class="card">{comp("ProjectHeader")}
<div class="row" style="align-items:center"><h1 style="margin:0">PR01 — Refonte de l’intranet</h1>{vis("RESTRICTED")}{chip("info","En cours (IN_PROGRESS)")}</div>
<div class="row muted" style="margin-top:8px;gap:28px;font-size:13px"><span>Client : <b style="color:var(--text)">Direction interne</b></span><span>Période : <b style="color:var(--text)">05/01/2027 → 30/06/2027</b></span><span>Chef de projet : <b style="color:var(--text)">Marc Dubois</b></span></div>
<div class="row" style="margin-top:14px"><span class="btn c">{ic("add",16)}Positionner un apprenti</span><span class="btn o">Planifier une réunion</span><span class="btn o">{ic("dl",16)}Rapport PDF</span><span class="btn t">Modifier la visibilité</span></div></div>
<div class="row"><div class="card grow" style="flex:1.6">{comp("TeamList")}<h2>Équipes et affectations</h2>
<table><tr><th>Membre</th><th>Équipe</th><th>Rôle</th><th>Taux</th><th>Affectation</th></tr>
<tr><td>Lucas Bernard <span class="muted">(COL)</span></td><td>Back-end</td><td>Développeur Java</td><td style="white-space:nowrap">100 %</td><td>{chip("neutral","Membre permanent")}</td></tr>
<tr><td>Camille Martin <span class="muted">(AP)</span></td><td>Front-end</td><td>Développeuse React</td><td>60 %</td><td>{chip("warning","En attente du MA (PROPOSED)","clock")}</td></tr>
<tr><td>Hugo Petit <span class="muted">(AP)</span></td><td>DevOps</td><td>Ingénieur cloud</td><td>50 %</td><td>{chip("success","Validée (VALIDATED)","ok")}</td></tr></table></div>
<div class="card grow">{comp("MilestoneTimeline")}<h2>Jalons</h2>
<table><tr><th>Jalon</th><th>Échéance</th><th>Statut / alerte calendrier</th></tr>
<tr><td><span style="color:#0B6E66">{ic("diamond",11)}</span> Cadrage &amp; architecture</td><td>15/01/2027</td><td>{chip("success","Atteint","ok")}</td></tr>
<tr><td><span style="color:#0B6E66">{ic("diamond",11)}</span> Recette V1</td><td>22/01/2027</td><td>{chip("warning","Conflit : C. Martin en EXAM","warn")}</td></tr>
<tr><td><span style="color:#0B6E66">{ic("diamond",11)}</span> Mise en production</td><td>12/03/2027</td><td>{chip("warning","Conflit : C. Martin en CLASS","warn")}</td></tr></table></div></div>
<div class="card">{comp("TaskKanban")}<h2>Tâches</h2><div class="kanban">
<div class="col"><h3>À faire (TO_DO)</h3><div class="task">T-14 · Maquettes React<small>Camille Martin</small></div><div class="task">T-15 · Tests E2E Playwright<small>Camille Martin</small></div></div>
<div class="col"><h3>En cours (IN_PROGRESS)</h3><div class="task">T-11 · API Projets<small>Lucas Bernard</small></div><div class="task">T-12 · Configuration Keycloak<small>Hugo Petit</small></div></div>
<div class="col"><h3>En revue (IN_REVIEW)</h3><div class="task">T-09 · Schéma de base de données<small>Lucas Bernard</small></div></div>
<div class="col"><h3>Terminée (DONE)</h3><div class="task">T-01 · Initialisation du dépôt<small>Hugo Petit</small></div><div class="task">T-02 · Pipeline CI GitHub Actions<small>Hugo Petit</small></div></div></div></div>
<div class="row"><div class="card grow">{comp("ArchitectureDiagram")}<h2>Architecture</h2>
<div style="border:1px dashed var(--ctrl);border-radius:8px;height:92px;display:flex;align-items:center;justify-content:center;color:var(--text2);font-size:13px">Aperçu : architecture-microservices-v2.png (ARCHITECTURE_DIAGRAM)</div>
<div class="muted" style="font-size:13px;margin:10px 0">React SPA, Spring Cloud Gateway, 6 services Spring Boot, PostgreSQL, MongoDB.</div><span class="btn o">Modifier l’architecture</span></div>
<div class="card grow" style="flex:1.3">{comp("ResourceTable")}<h2>Ressources et dépôts GitHub</h2>
<table><tr><th>Type</th><th>Ressource / dépôt</th><th>Détail / activité récente</th></tr>
<tr><td>{chip("neutral","CLOUD_SERVICE")}</td><td>Azure Container Apps</td><td class="muted">rg-sigl-2026 (recette et production)</td></tr>
<tr><td>{chip("neutral","SERVER")}</td><td>PostgreSQL Flexible Server</td><td class="muted">psql-sigl (une base par service)</td></tr>
<tr><td>{chip("neutral","GITHUB_REPO")}</td><td>Projet-SIGL/plateforme-sigl</td><td>Dernier commit : <i>feat(projets): add R1 check</i> (PR #42)</td></tr></table>
<div class="row" style="margin-top:10px"><span class="btn o">{ic("add",16)}Ajouter une ressource</span><span class="btn t">Lier un dépôt GitHub</span></div></div></div>
</main>''')

# 3. Positionner un apprenti ---------------------------------------------------
months = [("Janvier 2027",[("company","Entreprise"),("exam","EXAM 18 → 23/01"),("mile","◆ Recette V1 (22/01)")]),
          ("Février 2027",[("company","Entreprise (COMPANY_PERIOD)")]),
          ("Mars 2027",[("class","CLASS 08 → 19/03"),("mile","◆ Mise en production (12/03)")]),
          ("Avril 2027",[("company","Entreprise (COMPANY_PERIOD)")])]
mcells = "".join(f'<div class="grow"><div style="font-size:12px;font-weight:500;color:var(--text2);margin-bottom:4px">{m}</div>' + "".join(f'<div class="ev {k}">{t}</div>' for k,t in evs) + "</div>" for m,evs in months)
page("3-positionner-apprenti.html","Positionner un apprenti", appbar(["Emploi du temps","Projets","Apprentis","Tableau de bord"],"Projets","MD","Marc Dubois","Chef de projet (PROJECT_MANAGER)") + f'''
<main><div class="crumbs">Projets › Refonte de l’intranet (PR01) › <b>Positionner un apprenti</b> &nbsp;·&nbsp; /projets/:id/affecter</div>
<h1>Positionner un apprenti sur le projet PR01</h1>
<div class="card" style="padding-top:30px">{comp("AssignmentForm")}
<div class="row" style="gap:20px"><div class="grow"><div class="field sel"><label>Apprenti</label>Camille Martin — contrat du 01/09/2026 au 31/08/2027</div><div style="margin-top:4px">{comp("ApprenticeSelector",True)}</div></div>
<div class="grow"><div class="field"><label>Rôle sur le projet</label>Développeuse front-end React</div></div></div>
<div class="row" style="gap:20px;margin-top:20px"><div class="grow"><div class="field"><label>Début</label>05/01/2027</div></div><div class="grow"><div class="field"><label>Fin</label>30/04/2027</div><div class="helper">Doit rester dans le projet (05/01 → 30/06/2027) et dans le contrat (R4)</div></div>
<div class="grow"><div class="field"><label>Taux d’affectation (assignmentRate)</label>60 %</div></div></div></div>
<div class="card">{comp("AssignmentRateGauge")}<h2>Charge de l’apprentie du 05/01 au 30/04 (R1)</h2>
<div class="gauge" style="height:16px"><span style="width:30%;background:#7A8496"></span><span style="width:60%;background:var(--primary)"></span></div>
<div class="row" style="margin-top:8px;font-size:13px;align-items:center"><span><span class="dot" style="background:#7A8496"></span>Déjà affectée : 30 % (Portail client, VALIDATED)</span><span><span class="dot" style="background:var(--primary)"></span>Ce projet : 60 %</span><div class="grow"></div><b>Cumul : 90 % / 100 %</b>{chip("success","Règle R1 respectée","ok")}</div></div>
<div class="alert warning" style="margin-bottom:16px;position:relative">{ic("warn",20)}<div><b>2 conflits avec le calendrier d’alternance (R5)</b><br>
• Jalon « Recette V1 » (22/01/2027) : tombe pendant une période d’examens (EXAM 18/01 → 23/01).<br>
• Jalon « Mise en production » (12/03/2027) : tombe pendant une période d’école (CLASS 08/03 → 19/03).<br>
<i>Vous pouvez enregistrer l’affectation à l’état « Proposée » (PROPOSED) ou déplacer les jalons concernés.</i></div><span class="comp" style="background:#fff">&lt;ScheduleConflictBanner&gt;</span></div>
<div class="card">{comp("CrossCalendarPreview")}<h2>Calendrier de Camille Martin sur la période</h2><div class="row">{mcells}</div></div>
<div class="row" style="justify-content:flex-end"><span class="btn t">Annuler (retour à /projets/:id)</span><span class="btn c">Enregistrer l’affectation (PROPOSED)</span></div>
</main>''')

# 4. Planifier une réunion -----------------------------------------------------
page("4-planifier-reunion.html","Planifier une réunion", appbar(["Emploi du temps","Projets","Apprentis","Tableau de bord"],"Projets","MD","Marc Dubois","Chef de projet (PROJECT_MANAGER)") + f'''
<main><div class="crumbs">Projets › Refonte de l’intranet (PR01) › <b>Réunions et documents</b> &nbsp;·&nbsp; /projets/:id/reunions</div>
<h1>Planifier une réunion</h1>
<div class="row"><div class="card grow" style="padding-top:30px">{comp("MeetingPlanningForm")}
<div class="field"><label>Objet</label>Revue d’architecture et point Sprint 2</div>
<div class="row" style="margin-top:18px;gap:16px"><div class="grow"><div class="field sel"><label>Durée</label>60 minutes</div></div><div class="grow"><div class="field"><label>Fenêtre de recherche</label>10/05/2027 → 17/05/2027</div></div></div>
<div style="margin-top:16px;font-size:12px;color:var(--text2)">Participants</div>
<div style="margin-top:6px"><span class="cb"><i></i>Marc Dubois (CP)</span><span class="cb"><i></i>Camille Martin (AP)</span><span class="cb"><i></i>Lucas Bernard (COL)</span><span class="cb"><i class="off"></i>Thomas Roy (MA)</span></div>
<div style="margin-top:16px"><span class="btn c">{ic("search",16)}Rechercher les créneaux communs</span></div></div>
<div class="card grow">{comp("CommonSlotFinder")}<h2>Créneaux communs proposés</h2><div class="helper" style="margin:-6px 0 10px">Hors périodes CLASS, EXAM, UNAVAILABILITY et réunions existantes</div>
<table><tr><td style="width:28px"><span class="radio on"></span></td><td><b>Vendredi 14/05/2027, 10:00 – 11:00</b></td><td>{chip("success","3/3 disponibles","ok")}</td></tr>
<tr><td><span class="radio"></span></td><td>Lundi 17/05/2027, 14:00 – 15:00</td><td>{chip("success","3/3 disponibles","ok")}</td></tr>
<tr><td><span class="radio"></span></td><td>Mardi 11/05/2027, 09:00 – 10:00</td><td>{chip("warning","Partiel 2/3 : C. Martin en EXAM","warn")}</td></tr></table>
<div class="row" style="margin-top:14px;align-items:center"><div class="field grow"><label>Ordre du jour (AGENDA)</label>odj-sprint2-pr01.pdf</div><span class="btn o">Parcourir…</span></div>
<div style="margin-top:14px;text-align:right"><span class="btn c">Confirmer et notifier les participants</span></div></div></div>
<div class="row"><div class="card grow" style="flex:1.3">{comp("MeetingList")}<h2>Réunions du projet</h2>
<table><tr><th>Réunion</th><th>Date</th><th>Ordre du jour (AGENDA)</th><th>Compte rendu (MINUTES)</th></tr>
<tr><td>Point de lancement PR01</td><td>15/01/2027</td><td>odj-lancement.pdf <span class="muted">v1</span></td><td>cr-lancement.pdf <span class="muted">v2</span> <span class="btn t">Télécharger</span></td></tr>
<tr><td>Revue Sprint 1</td><td>12/02/2027</td><td>odj-sprint1.pdf <span class="muted">v1</span></td><td><span class="btn o">Rédiger / déposer le CR</span></td></tr></table></div>
<div class="card grow">{comp("MinutesEditor")}<h2>Compte rendu — Revue Sprint 1</h2>
<div class="field"><label>Titre</label>Compte rendu Revue Sprint 1</div>
<div class="field" style="margin-top:14px;height:64px"><label>Contenu</label>Décisions : validation de l’API Gateway et du schéma PostgreSQL…</div>
<div class="row" style="margin-top:12px;align-items:center"><span class="chip st-neutral">Type : MINUTES</span><div class="grow"></div><span class="btn c">Déposer une nouvelle version</span></div>
<div style="margin-top:8px">{comp("DocumentManager",True)} <span class="helper">versions et commentaires</span></div></div></div>
</main>''')

# 5. Saisir une appréciation ---------------------------------------------------
crit = [("Qualité du développement et couverture de tests (≥ 70 %)",2),("Compréhension de l’architecture microservices et des API REST",2),("Autonomie et respect des échéances (jalons du projet)",3),("Communication et travail en équipe Scrum",2)]
levels = ["Non acquis","En cours d’acquisition","Acquis","Maîtrisé"]
rows = "".join(f"<tr><td>{i+1}. {c}</td>" + "".join(f'<td style="text-align:center"><span class="radio{" on" if j==v else ""}"></span></td>' for j in range(4)) + "</tr>" for i,(c,v) in enumerate(crit))
page("5-saisir-appreciation.html","Saisir une appréciation", appbar(["Emploi du temps","Projets","Apprentis","Tableau de bord"],"Apprentis","TR","Thomas Roy","Maître d’apprentissage (MASTER)") + f'''
<main><div class="crumbs">Apprentis › Camille Martin (AP01) › <b>Appréciations et fiche de synthèse</b> &nbsp;·&nbsp; /apprentis/:id/evaluations</div>
<h1>Appréciation de Camille Martin</h1>
<div class="card"><div class="row muted" style="gap:10px 30px;font-size:13px;flex-wrap:wrap;align-items:center"><span>École : <b style="color:var(--text)">ESEO</b></span><span>Maître d’apprentissage : <b style="color:var(--text)">Thomas Roy (MA01)</b></span><span>Période évaluée : <b style="color:var(--text)">Semestre 1 (2026-S1)</b></span><span>Projet : <b style="color:var(--text)">PR01 — Refonte de l’intranet</b></span><span>Évaluateur : <b style="color:var(--text)">Thomas Roy</b> {chip("success","a encadré l’apprentie (R3)","ok")}</span></div></div>
<div class="card">{comp("SkillGridForm")}<h2>Grille de compétences — référentiel commun</h2>
<table><tr><th>Critère (Criterion)</th>{"".join(f'<th style="text-align:center;width:130px">{l}</th>' for l in levels)}</tr>{rows}</table>
<div style="margin-top:6px">{comp("CriterionLevelSelector",True)}</div>
<div class="field" style="margin-top:18px"><label>Commentaire global</label>Très bonne intégration dans l’équipe front-end. Les composants React et les tests Vitest sont livrés dans les temps.</div>
<div class="row" style="margin-top:14px;align-items:center"><span class="muted" style="font-size:13px">État de l’appréciation :</span>{chip("neutral","Brouillon (DRAFT)")}<div class="grow"></div><span class="btn o">Enregistrer le brouillon</span><span class="btn c">Soumettre (SUBMITTED)</span></div></div>
<div class="card">{comp("AppraisalSummaryView")}<h2>Fiche de synthèse du semestre (AppraisalSummary)</h2>
<div class="row" style="align-items:center;gap:24px;font-size:13px"><span>Appréciation du chef de projet {chip("success","Validée (VALIDATED)","ok")}</span><span>Appréciation du maître {chip("success","Validée (VALIDATED)","ok")}</span><div class="grow"></div><span>Fiche : {chip("success","Validée par le maître (validatedByMaster = true)","ok")}</span></div>
<div class="alert info" style="margin-top:12px">{ic("info",20)}<div>La validation de la fiche par le maître attitré fait passer les appréciations regroupées à VALIDATED (M05, D02). Seul le RH peut ensuite la transmettre à l’école (R9) ; l’école ne la lit qu’une fois transmise (D01).</div></div>
<div class="row" style="margin-top:14px;align-items:flex-start"><span class="btn t">{ic("dl",16)}Prévisualiser le PDF</span><div class="grow"></div>
<div style="text-align:right"><span class="btn d">Valider la fiche de synthèse (MA attitré — M05, D02)</span><div class="helper">Déjà validée</div>{comp("SummaryValidationButton",True)}</div>
<div style="text-align:right"><span class="btn d">{ic("send",16)}Transmettre à l’école (RH — R9)</span><div class="helper">Réservé au RH</div>{comp("SendToSchoolButton",True)}</div></div></div>
</main>''')

# 6. Tableau de bord RH / direction --------------------------------------------
def bar(p, color="var(--primary)"):
    return f'<div class="gauge" style="width:220px"><span style="width:{p}%;background:{color}"></span></div>'
page("6-tableau-de-bord.html","Tableau de bord RH / direction", appbar(["Projets","Apprentis","Tableau de bord"],"Tableau de bord","SL","Sophie Laurent","Responsable RH (HR)") + f'''
<main><div class="crumbs">/tableau-de-bord</div>
<div class="row" style="align-items:center"><h1 class="grow" style="margin:0 0 4px">Tableau de bord RH / direction</h1><span class="btn o">{ic("dl",16)}Exporter les indicateurs (CSV / PDF)</span><span class="comp in">&lt;IndicatorExportButton&gt;</span></div>
<div class="tabs"><div class="on">Vue RH — suivi des affectations</div><div>Vue direction — portefeuille de projets</div></div>
<div style="position:relative;margin-bottom:16px"><div class="row">
<div class="kpi"><div class="l">Projets actifs (IN_PROGRESS)</div><div class="v">12</div><div style="display:flex;gap:6px;flex-wrap:wrap">{vis("INTERNAL_PUBLIC",True).replace(" <span style=\"opacity:.75;font-weight:400\">(INTERNAL_PUBLIC)</span>"," : 8")}{vis("RESTRICTED",True).replace(" <span style=\"opacity:.75;font-weight:400\">(RESTRICTED)</span>"," : 3")}{vis("CONFIDENTIAL",True).replace(" <span style=\"opacity:.75;font-weight:400\">(CONFIDENTIAL)</span>"," : 1")}</div></div>
<div class="kpi"><div class="l">Apprentis en contrat actif</div><div class="v">18</div><div class="muted" style="font-size:13px">3 écoles</div></div>
<div class="kpi"><div class="l">Jalons en retard</div><div class="v" style="color:var(--error)">2</div>{chip("error","JalonEnRetard","err")}</div>
<div class="kpi"><div class="l">Conflits calendrier ouverts</div><div class="v" style="color:var(--warning)">3</div>{chip("warning","cours / examens","warn")}</div></div>
<div style="margin-top:6px">{comp("PortfolioOverview",True)}</div></div>
<div class="alert error" style="margin-bottom:16px;position:relative">{ic("err",20)}<div><b>Jalon en retard</b> — Projet PR04 (Migration Cloud) : jalon « Livraison recette » prévu le 10/01/2027, retard de 8 jours. <u>Voir le projet</u></div><span class="comp" style="background:#fff">&lt;LateMilestoneList&gt;</span></div>
<div class="card">{comp("HrAssignmentTable")}<h2>Charge et alertes par apprenti</h2>
<table><tr><th>Apprenti</th><th>École</th><th>Maître (MASTER)</th><th>Projets actifs</th><th>Cumul des taux (R1)</th><th>Alertes calendrier (R5)</th><th>Fiche de synthèse (R9)</th></tr>
<tr><td>Camille Martin</td><td>ESEO</td><td>Thomas Roy</td><td>PR01 (60 %), PR02 (30 %)</td><td>90 % / 100 %</td><td>{chip("warning","2 jalons en EXAM / CLASS","warn")}</td><td>{chip("success","Validée","ok")} <span class="btn t">{ic("send",14)}Transmettre</span></td></tr>
<tr><td>Hugo Petit</td><td>ESEO</td><td>Claire Morel</td><td>PR01 (50 %), PR04 (50 %)</td><td>100 % / 100 % <span class="muted">(max)</span></td><td>{chip("success","Aucun conflit","ok")}</td><td>{chip("warning","En attente du maître","clock")}</td></tr>
<tr><td>Léa Garnier</td><td>ENSIM</td><td>Marc Dubois</td><td class="muted">Aucun projet</td><td>0 % <span class="muted">(non affectée)</span></td><td>{chip("info","À positionner","info")}</td><td class="muted">—</td></tr></table></div>
<div class="card">{comp("TeamWorkloadChart")}<h2>Charge par équipe projet</h2>
<div class="row" style="gap:40px;font-size:13px"><div class="grow"><div style="display:flex;justify-content:space-between;margin-bottom:6px"><span>Équipe front-end (PR01)</span><b>85 %</b></div><div class="gauge"><span style="width:85%;background:var(--primary)"></span></div></div><div class="grow"><div style="display:flex;justify-content:space-between;margin-bottom:6px"><span>Équipe back-end (PR01)</span><b>95 %</b></div><div class="gauge"><span style="width:95%;background:var(--warning)"></span></div></div><div class="grow"><div style="display:flex;justify-content:space-between;margin-bottom:6px"><span>Équipe cloud (PR04)</span><b>65 %</b></div><div class="gauge"><span style="width:65%;background:var(--primary)"></span></div></div></div></div>
</main>''')
print("ok")
