import pathlib
import re
import sys

pn = pathlib.Path(sys.argv[1])

# 1. Parchear phone.rs: CPUs lentas pasan a Tier::Warned (permite "Build anyway")
phone_path = pn / "recompiler/src/phone.rs"
src = phone_path.read_text()

old_cpu = (
    "    let cpu = match known {\n"
    "        Some(Tier::Fine) => Tier::Fine,\n"
    "        _ if unknown => Tier::Warned,\n"
    "        Some(tier) => tier,\n"
    "        None => Tier::Warned,\n"
    "    };"
)
new_cpu = (
    "    let cpu = match known {\n"
    "        Some(Tier::Fine) => Tier::Fine,\n"
    "        _ => Tier::Warned,\n"
    "    };"
)

if old_cpu not in src:
    raise SystemExit("ERROR: No se encontro el bloque cpu en phone.rs")
src = src.replace(old_cpu, new_cpu, 1)

old_why = "} else if tier == Tier::Warned {"
new_why = (
    "} else if tier == Tier::Warned && cpu == Tier::Warned && known.is_some() {\n"
    '        "this phone\'s processor is slower, building takes long - you can still try".to_owned()\n'
    "    } else if tier == Tier::Warned {"
)
if old_why in src:
    src = src.replace(old_why, new_why, 1)

phone_path.write_text(src)
print("[PATCH OK] phone.rs actualizado: CPUs lentas -> Tier::Warned")

# 2. Verificar que shaders.rs tenga LARGEST en 2 GB (2 << 30)
shaders_path = pn / "recompiler/src/shaders.rs"
sh = shaders_path.read_text()
if "const LARGEST: u64 = 2 << 30;" in sh:
    print("[CHECK OK] shaders.rs ya tiene LARGEST = 2 << 30 (2 GB)")
else:
    sh2, n = re.subn(r"const LARGEST: u64 = [^;]+;", "const LARGEST: u64 = 2 << 30;", sh, count=1)
    if n != 1:
        raise SystemExit("ERROR: No se encontro LARGEST en shaders.rs")
    shaders_path.write_text(sh2)
    print("[PATCH OK] shaders.rs actualizado: LARGEST = 2 << 30 (2 GB)")
