const { execSync } = require('child_process');
const fs = require('fs');

console.log('Generating Javadoc documentation...');

try {
  execSync('mvn javadoc:javadoc', { stdio: 'inherit' });
} catch (e) {
  const winMvn = 'C:\\Users\\Krishiv Wahi\\.m2\\wrapper\\dists\\apache-maven-3.9.16-bin\\5grr65jo27hi51sujmtcldfovl\\apache-maven-3.9.16\\bin\\mvn.cmd';
  if (fs.existsSync(winMvn)) {
    execSync(`"${winMvn}" javadoc:javadoc`, { stdio: 'inherit' });
  } else {
    console.error('Maven binary not found. Ensure Maven is installed or added to PATH.');
    process.exit(1);
  }
}
