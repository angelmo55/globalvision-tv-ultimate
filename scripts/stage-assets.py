import pathlib,shutil,sys,re
source,target=map(pathlib.Path,sys.argv[1:3])
if target.exists():shutil.rmtree(target)
shutil.copytree(source,target)
if len(sys.argv)>3 and sys.argv[3]:
 key=pathlib.Path(sys.argv[3]).read_text().strip()
 if not re.fullmatch('[a-f0-9]{32}',key):raise SystemExit('Invalid TMDB key')
 p=target/'ultimate/lumaplay/js/luma-metadata.js'
 p.write_text(re.sub(r"var DEFAULT_TMDB_KEY='[^']*';","var DEFAULT_TMDB_KEY='"+key+"';",p.read_text()))
