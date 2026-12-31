require "fileutils"
require "minitest/autorun"
require "tmpdir"
require_relative "../lib/store_listing"

class StoreListingTest < Minitest::Test
  def setup
    @root = Dir.mktmpdir
    write("store/icon/icon-216.png", "icon")
    %w[ar en-US].each do |lang|
      %w[title short_description full_description changelogs/7].each { write("#{lang(lang)}/#{_1}.txt", "#{lang} #{_1}\n") }
      (1..3).each { write("#{lang(lang)}/images/phoneScreenshots/#{_1}.png", "picture") }
    end
  end

  def teardown = FileUtils.remove_entry(@root)

  def lang(name) = "fastlane/metadata/android/#{name}"

  def write(path, text)
    file = File.join(@root, path)
    FileUtils.mkdir_p(File.dirname(file))
    File.write(file, text)
  end

  def test_reads_both_languages
    english, arabic = StoreListing.new(@root, 7).pages
    assert_equal %w[en-US ar], [english.lang, arabic.lang]
    assert_equal({ appName: "ar title", appDesc: "ar full_description", briefInfo: "ar short_description",
                   newFeatures: "ar changelogs/7" }, arabic.texts)
    assert_equal %w[1.png 2.png 3.png], (arabic.screenshots.map { File.basename(_1) })
  end

  def test_refuses_what_is_missing_or_too_large
    assert_raises(RuntimeError) { StoreListing.new(@root, 8) }
    write("#{lang('ar')}/short_description.txt", "x" * 81)
    assert_raises(RuntimeError) { StoreListing.new(@root, 7) }
    write("#{lang('ar')}/short_description.txt", "x")
    write("#{lang('ar')}/images/phoneScreenshots/1.png", "x" * 2_000_001)
    assert_raises(RuntimeError) { StoreListing.new(@root, 7) }
    FileUtils.rm(File.join(@root, lang("ar"), "images/phoneScreenshots/1.png"))
    assert_raises(RuntimeError) { StoreListing.new(@root, 7) }
  end
end
