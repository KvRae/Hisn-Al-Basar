# Reads and raises the version in version.properties, which Gradle builds from.
class VersionFile
  TYPES = %w[major minor patch].freeze

  attr_reader :name, :code

  def initialize(path)
    @path = path
    @text = File.read(path, encoding: "UTF-8")
    @name = value("VERSION_NAME", /\d+\.\d+\.\d+/)
    @code = value("VERSION_CODE", /[1-9]\d*/).to_i
  end

  def tag = "v#{name}"

  # The stores only accept an update whose code is higher, so the code always goes up by one.
  def bump(type)
    index = TYPES.index(type.to_s) or raise ArgumentError, "type must be patch, minor or major, not #{type.inspect}"
    parts = name.split(".").map(&:to_i)
    parts[index] += 1
    parts.fill(0, index + 1)
    replace("VERSION_NAME", name, parts.join("."))
    replace("VERSION_CODE", code, code + 1)
    File.write(@path, @text)
    initialize(@path)
    self
  end

  private

  def value(key, pattern)
    found = @text.scan(/^#{key}=(.*?)\s*$/).flatten
    raise "#{@path} needs exactly one #{key}" unless found.size == 1
    raise "#{key} isn't valid: #{found.first.inspect}" unless found.first.match?(/\A#{pattern}\z/)

    found.first
  end

  def replace(key, old, new)
    @text = @text.sub(/^#{key}=#{Regexp.escape(old.to_s)}/, "#{key}=#{new}")
  end
end
