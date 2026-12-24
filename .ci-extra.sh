# Звіти тестування ПЗ25: знімки з UI-тестів, HTML-звіти JUnit і JaCoCo як зображення, підсумок
M=practical_25/build
for f in $M/test-screens/*.png; do [ -f "$f" ] && cp "$f" "/tmp/extra/test_$(basename $f)"; done
shot() { [ -f "$1" ] && google-chrome --headless=new --no-sandbox --disable-gpu --hide-scrollbars --window-size=1280,${3:-900} --screenshot="/tmp/extra/$2.png" "file://$PWD/$1" >/dev/null 2>&1 || true; }
shot $M/reports/tests/testDebugUnitTest/index.html report_tests 820
for c in $M/reports/tests/testDebugUnitTest/classes/*.html; do n=$(basename $c .html | sed 's/ua.kpi.practical_25.//'); shot "$c" "report_class_$n" 900; done
shot $M/reports/coverage/test/debug/index.html report_coverage 700
P=$(ls -d $M/reports/coverage/test/debug/ua.kpi.practical_25.logic 2>/dev/null); [ -n "$P" ] && shot $P/index.html report_coverage_logic 600
python3 - <<'PY' > /tmp/extra/test_summary.txt
import glob, xml.etree.ElementTree as ET
for f in sorted(glob.glob('practical_25/build/test-results/testDebugUnitTest/*.xml')):
    r=ET.parse(f).getroot(); print(r.get('name'), 'tests', r.get('tests'), 'failures', r.get('failures'), 'errors', r.get('errors'), 'time', r.get('time'))
    for tc in r.findall('testcase'):
        st='FAIL' if tc.find('failure') is not None or tc.find('error') is not None else 'ok'
        print('   ', st, tc.get('name'))
        fl=tc.find('failure') if tc.find('failure') is not None else tc.find('error')
        if fl is not None: print('       ', (fl.get('message') or '')[:300])
PY
ls $M/reports/coverage/test/debug/ > /tmp/extra/coverage_dirs.txt 2>&1 || true
