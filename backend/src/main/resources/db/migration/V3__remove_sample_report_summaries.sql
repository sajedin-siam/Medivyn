update medical_report
set ai_summary = null
where ai_summary = 'Values are mostly within normal ranges. One marker is slightly elevated; discuss with your doctor.';
