require "fileutils"
require_relative "changelog"

# What is new, in one file for each language and version code, to paste into the stores.
class StoreNotes
  FOLDER = "fastlane/metadata/android".freeze
  LANGUAGES = %w[ar en-US].freeze
  LIMIT = 500 # as in store/check_store.py

  def self.path(language, code) = "#{FOLDER}/#{language}/changelogs/#{code}.txt"

  # Fails unless the notes of this version are written. Without a store listing there is nothing to check.
  def self.check(root, code)
    return unless Dir.exist?(File.join(root, FOLDER))

    LANGUAGES.map { path(_1, code) }.each do |path|
      file = File.join(root, path)
      text = File.exist?(file) ? File.read(file, encoding: "UTF-8") : ""
      raise "#{path} is missing or empty" if text.strip.empty?
      raise "#{path} still says #{Changelog::TODO}" if text.include?(Changelog::TODO)
    end
  end

  # Fails for notes that are too long, so make this before changing any file.
  def initialize(arabic: nil, english: nil)
    @texts = LANGUAGES.zip([arabic, english].map { |notes| Changelog.lines(notes).map { "• #{_1}" }.join("\n") }).to_h
    @texts.each do |language, text|
      raise "The notes for #{language} have #{text.length} characters, #{LIMIT} are allowed" if text.length > LIMIT
    end
  end

  # Returns the paths of the new files, seen from root.
  def write(root, code)
    @texts.map do |language, text|
      path = StoreNotes.path(language, code)
      FileUtils.mkdir_p(File.dirname(File.join(root, path)))
      File.write(File.join(root, path), "#{text}\n")
      path
    end
  end
end
