import re
import subprocess
import xml.etree.ElementTree as ET

with open("docs_bab3/3.13_time_schedule_gantt.svg", "r") as f:
    content = f.read()

# Replace bare & with &amp; if not already &amp;
content = re.sub(r'&(?!(amp|lt|gt|quot|apos);)', '&amp;', content)
# Fix rx="6 6 0 0" to rx="6"
content = content.replace('rx="6 6 0 0"', 'rx="6"')

with open("docs_bab3/3.13_time_schedule_gantt.svg", "w") as f:
    f.write(content)

# Validate XML
ET.parse("docs_bab3/3.13_time_schedule_gantt.svg")
print("XML is perfectly valid!")

# Convert to PNG
cmd = ["magick", "-density", "150", "docs_bab3/3.13_time_schedule_gantt.svg", "docs_bab3/3.13_time_schedule_gantt.png"]
res = subprocess.run(cmd, capture_output=True, text=True)
print("Magick result:", res.returncode, res.stdout, res.stderr)
