"""What each of LabA's strikes met, in the last run: python results.py"""
import lab
f = sorted((lab.LAB / 'LabA' / 'kata_trace').glob('anomalies_*.log'))[-1]
for l in f.read_text(encoding='utf-8', errors='replace').splitlines():
    if '\tSTRIKE\t' in l and ('hit ' in l or 'miss ' in l or 'refused' in l or 'dropped' in l): print(l.split('\tSTRIKE\t')[1][:230])
