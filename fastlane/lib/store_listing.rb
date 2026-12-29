# The store page in both languages, from the files that both stores share.
class StoreListing
  Page = Struct.new(:lang, :texts, :icon, :screenshots, keyword_init: true)

  FOLDER = "fastlane/metadata/android".freeze
  LANGUAGES = %w[en-US ar].freeze # Huawei uses the same names. English is the default there, so it comes first.
  PRIVACY_POLICY = "https://kvrae.tech/hisn-al-basar-website/en/privacy/".freeze
  # Huawei's names, our files and Huawei's limits.
  TEXTS = {
    appName: ["title.txt", 64],
    appDesc: ["full_description.txt", 8000],
    briefInfo: ["short_description.txt", 80]
  }.freeze
  NEW_FEATURES = 500
  SCREENSHOTS = (3..8)
  LARGEST_PICTURE = 2_000_000 # bytes

  attr_reader :pages

  # Reads and checks everything, so that nothing is sent when a part is missing.
  def initialize(root, code)
    @pages = LANGUAGES.map do |lang|
      folder = File.join(root, FOLDER, lang)
      texts = TEXTS.merge(newFeatures: ["changelogs/#{code}.txt", NEW_FEATURES])
      Page.new(
        lang: lang,
        texts: texts.transform_values { |file, limit| read(File.join(folder, file), limit) },
        icon: picture(File.join(root, "store", "icon", "icon-216.png")),
        screenshots: screenshots(File.join(folder, "images", "phoneScreenshots"))
      )
    end
  end

  def privacy_policy = PRIVACY_POLICY

  private

  def read(path, limit)
    text = File.exist?(path) ? File.read(path, encoding: "UTF-8").strip : ""
    raise "#{path} is missing or empty" if text.empty?
    raise "#{path} has #{text.length} characters, #{limit} are allowed" if text.length > limit

    text
  end

  def screenshots(folder)
    files = Dir[File.join(folder, "*.png")].sort_by { File.basename(_1).to_i }
    raise "#{folder} has #{files.size} screenshots, Huawei wants 3 to 8" unless SCREENSHOTS.cover?(files.size)

    files.map { picture(_1) }
  end

  def picture(path)
    raise "#{path} is missing" unless File.exist?(path)
    raise "#{path} is larger than 2 MB" if File.size(path) > LARGEST_PICTURE

    path
  end
end
