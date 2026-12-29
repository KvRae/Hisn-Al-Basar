require "minitest/autorun"
require "tmpdir"
require_relative "../lib/changelog"
require_relative "../lib/version_file"

class VersionTest < Minitest::Test
  def setup
    @dir = Dir.mktmpdir
    @properties = File.join(@dir, "version.properties")
    @changelog = File.join(@dir, "CHANGELOG.md")
    File.write(@changelog, "# Changelog\n\n## 1.2.3 (7) - 2027-01-01\n\n### English\n\n- Old\n")
  end

  def teardown = FileUtils.remove_entry(@dir)

  def version(text = "# Kept\nVERSION_NAME=1.2.3\nVERSION_CODE=7\n")
    File.write(@properties, text)
    VersionFile.new(@properties)
  end

  def test_bump
    { "patch" => "1.2.4", "minor" => "1.3.0", "major" => "2.0.0" }.each do |type, name|
      assert_equal [name, 8], version.bump(type).then { [_1.name, _1.code] }
      assert_equal "# Kept\nVERSION_NAME=#{name}\nVERSION_CODE=8\n", File.read(@properties)
    end
  end

  def test_carries_no_digit_over
    assert_equal ["1.9.10", 10], version("VERSION_NAME=1.9.9\nVERSION_CODE=9\n").bump(:patch).then { [_1.name, _1.code] }
  end

  def test_refuses_what_it_does_not_know
    before = version
    assert_raises(ArgumentError) { before.bump("huge") }
    assert_equal "1.2.3", VersionFile.new(@properties).name
    ["VERSION_NAME=1.0\nVERSION_CODE=1\n", "VERSION_NAME=1.0.0\nVERSION_CODE=0\n", "VERSION_NAME=1.0.0\n",
     "VERSION_NAME=1.0.0;x\nVERSION_CODE=1\n", "VERSION_NAME=1.0.0\nVERSION_NAME=1.0.1\nVERSION_CODE=1\n"].each do |text|
      assert_raises(RuntimeError, text) { version(text) }
    end
  end

  def test_changelog_entry
    log = Changelog.new(@changelog)
    log.add(version.bump(:patch), arabic: "أول؛ ثان", english: "One; two", date: "2027-02-01")
    assert_equal "### العربية\n\n- أول\n- ثان\n\n### English\n\n- One\n- two", log.notes("1.2.4")
    assert_match(/\A# Changelog\n\n## 1\.2\.4 \(8\) - 2027-02-01\n.*## 1\.2\.3 /m, File.read(@changelog))
    assert_equal "### English\n\n- Old", Changelog.new(@changelog).notes("1.2.3")
  end

  def test_unfinished_notes_are_not_published
    log = Changelog.new(@changelog)
    log.add(version.bump(:patch), english: "Only English")
    assert_raises(RuntimeError) { log.notes("1.2.4") }
    assert_raises(RuntimeError) { log.notes("1.2") }
  end
end
